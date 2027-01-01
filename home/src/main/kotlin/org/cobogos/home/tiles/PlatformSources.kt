package org.cobogos.home.tiles

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.cobogos.home.R
import org.cobogos.tiles.TileAction
import org.cobogos.tiles.TileActionIcon

/** What Android tells of the apps. In tests and previews another implementation stands in. */
interface PlatformSources {
    val notifications: StateFlow<Map<String, List<NotificationFacts>>>
    val media: StateFlow<Map<String, MediaFacts>>
}

/** What [TileListener] last saw. It is empty until the user, or the system image, lets Home listen. */
object ListenerSources : PlatformSources {
    internal val notificationsNow = MutableStateFlow(emptyMap<String, List<NotificationFacts>>())
    internal val mediaNow = MutableStateFlow(emptyMap<String, MediaFacts>())
    override val notifications = notificationsNow.asStateFlow()
    override val media = mediaNow.asStateFlow()
}

/** Reads what a notification says. */
fun factsOf(sbn: StatusBarNotification): NotificationFacts {
    val notification = sbn.notification
    val extras = notification.extras
    val most = extras.getInt(Notification.EXTRA_PROGRESS_MAX)
    val done = extras.getInt(Notification.EXTRA_PROGRESS)
    fun text(key: String) = extras.getCharSequence(key)?.toString().orEmpty()
    return NotificationFacts(
        key = sbn.key,
        title = text(Notification.EXTRA_TITLE),
        text = text(Notification.EXTRA_TEXT),
        postedAt = sbn.postTime,
        number = notification.number,
        progress = if (most > 0 && !extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)) (done.toFloat() / most).coerceIn(0f, 1f) else null,
        ongoing = notification.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE) != 0,
        sensitive = notification.visibility == Notification.VISIBILITY_SECRET,
        summary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
        // A reply needs a keyboard, which a Tile does not have.
        actions = notification.actions.orEmpty().filter { it.remoteInputs.isNullOrEmpty() }.map { TileAction(it.title?.toString().orEmpty(), it.actionIntent) },
    )
}

/** Listens to notifications and to what is playing, for the Derived Tiles. */
class TileListener : NotificationListenerService() {
    private var playing = emptyList<Playing>()
    private val sessions get() = getSystemService(MediaSessionManager::class.java)
    private val component get() = ComponentName(this, TileListener::class.java)
    private val onSessions = MediaSessionManager.OnActiveSessionsChangedListener { follow(it.orEmpty()) }

    /** What is waiting, by key. One that comes or goes changes only itself: reading them all again copies every one of them. */
    private val waiting = LinkedHashMap<String, Pair<String, NotificationFacts>>()

    /** What an app is playing. Its picture is copied when the song changes, and not each time the player says where it is. */
    private inner class Playing(val controller: MediaController) : MediaController.Callback() {
        private var metadata = controller.metadata
        private var state = controller.playbackState?.state
        var facts = read()
            private set

        private fun read() = mediaFactsOf(this@TileListener, controller.packageName, metadata, state)

        private fun changed() {
            facts = read()
            showMedia()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            this.metadata = metadata
            changed()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            if (state?.state == this.state) return
            this.state = state?.state
            changed()
        }

        override fun onSessionDestroyed() {
            metadata = null
            changed()
        }
    }

    override fun onListenerConnected() {
        readNotifications()
        sessions.addOnActiveSessionsChangedListener(onSessions, component)
        follow(sessions.getActiveSessions(component))
    }

    override fun onListenerDisconnected() {
        sessions.removeOnActiveSessionsChangedListener(onSessions)
        follow(emptyList())
        waiting.clear()
        showNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        take(sbn)
        showNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (waiting.remove(sbn.key) != null) showNotifications()
    }

    private fun readNotifications() {
        val all = try {
            activeNotifications.orEmpty()
        } catch (_: RuntimeException) {
            return // The connection is going away, and onListenerDisconnected follows.
        }
        waiting.clear()
        all.forEach(::take)
        showNotifications()
    }

    private fun take(sbn: StatusBarNotification) {
        // Playing media has a notification too, and the session says more.
        if (sbn.notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) waiting -= sbn.key
        else waiting[sbn.key] = sbn.packageName to factsOf(sbn)
    }

    private fun showNotifications() {
        ListenerSources.notificationsNow.value = waiting.values.groupBy({ it.first }, { it.second })
    }

    private fun follow(now: List<MediaController>) {
        playing.forEach { it.controller.unregisterCallback(it) }
        playing = now.map(::Playing)
        playing.forEach { it.controller.registerCallback(it) }
        showMedia()
    }

    private fun showMedia() {
        // The system lists the most important session of an app first.
        ListenerSources.mediaNow.value = playing.distinctBy { it.controller.packageName }.mapNotNull { one -> one.facts?.let { one.controller.packageName to it } }.toMap()
    }
}

internal fun mediaFactsOf(context: Context, packageName: String, metadata: MediaMetadata?, state: Int?): MediaFacts? {
    if (metadata == null || state == null || state == PlaybackState.STATE_NONE || state == PlaybackState.STATE_STOPPED || state == PlaybackState.STATE_ERROR) return null
    val playing = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
    fun text(vararg keys: String) = keys.firstNotNullOfOrNull { metadata.getText(it)?.toString()?.ifBlank { null } }.orEmpty()
    fun image(vararg keys: String): Bitmap? = keys.firstNotNullOfOrNull { metadata.getBitmap(it) }
    fun action(name: Int, key: Int, icon: TileActionIcon) = TileAction(context.getString(name), MediaKeyReceiver.intent(context, packageName, key), icon)
    return MediaFacts(
        text(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, MediaMetadata.METADATA_KEY_TITLE),
        text(MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, MediaMetadata.METADATA_KEY_ALBUM),
        image(MediaMetadata.METADATA_KEY_ALBUM_ART, MediaMetadata.METADATA_KEY_ART, MediaMetadata.METADATA_KEY_DISPLAY_ICON),
        playing,
        listOf(
            action(R.string.media_previous, KeyEvent.KEYCODE_MEDIA_PREVIOUS, TileActionIcon.Previous),
            if (playing) action(R.string.media_pause, KeyEvent.KEYCODE_MEDIA_PAUSE, TileActionIcon.Pause) else action(R.string.media_play, KeyEvent.KEYCODE_MEDIA_PLAY, TileActionIcon.Play),
            action(R.string.media_next, KeyEvent.KEYCODE_MEDIA_NEXT, TileActionIcon.Next),
        ),
    )
}

/** Carries a tap on a media Tile to the session of its app. */
class MediaKeyReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: android.content.Intent) {
        val key = intent.getIntExtra("key", 0)
        val packageName = intent.getStringExtra("package") ?: return
        val sessions = try {
            context.getSystemService(MediaSessionManager::class.java).getActiveSessions(ComponentName(context, TileListener::class.java))
        } catch (_: SecurityException) {
            return
        }
        val controls = sessions.find { it.packageName == packageName }?.transportControls ?: return
        when (key) {
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> controls.skipToPrevious()
            KeyEvent.KEYCODE_MEDIA_PAUSE -> controls.pause()
            KeyEvent.KEYCODE_MEDIA_PLAY -> controls.play()
            KeyEvent.KEYCODE_MEDIA_NEXT -> controls.skipToNext()
        }
    }

    companion object {
        fun intent(context: Context, packageName: String, key: Int): PendingIntent = PendingIntent.getBroadcast(
            context,
            key,
            android.content.Intent(context, MediaKeyReceiver::class.java).setData(android.net.Uri.fromParts("media", packageName, null)).putExtra("package", packageName).putExtra("key", key),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
