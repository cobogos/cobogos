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
    private var controllers = emptyList<MediaController>()
    private val sessions get() = getSystemService(MediaSessionManager::class.java)
    private val component get() = ComponentName(this, TileListener::class.java)
    private val onSessions = MediaSessionManager.OnActiveSessionsChangedListener { follow(it.orEmpty()) }
    private val onMedia = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = readMedia()
        override fun onPlaybackStateChanged(state: PlaybackState?) = readMedia()
        override fun onSessionDestroyed() = readMedia()
    }

    override fun onListenerConnected() {
        readNotifications()
        sessions.addOnActiveSessionsChangedListener(onSessions, component)
        follow(sessions.getActiveSessions(component))
    }

    override fun onListenerDisconnected() {
        sessions.removeOnActiveSessionsChangedListener(onSessions)
        follow(emptyList())
        ListenerSources.notificationsNow.value = emptyMap()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = readNotifications()
    override fun onNotificationRemoved(sbn: StatusBarNotification) = readNotifications()

    private fun readNotifications() {
        val all = try {
            activeNotifications.orEmpty()
        } catch (_: RuntimeException) {
            return // The connection is going away, and onListenerDisconnected follows.
        }
        ListenerSources.notificationsNow.value = all
            // Playing media has a notification too, and the session says more.
            .filterNot { it.notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION) }
            .groupBy({ it.packageName }, ::factsOf)
    }

    private fun follow(now: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(onMedia) }
        controllers = now
        controllers.forEach { it.registerCallback(onMedia) }
        readMedia()
    }

    private fun readMedia() {
        // The system lists the most important session of an app first.
        ListenerSources.mediaNow.value = controllers.distinctBy { it.packageName }.mapNotNull { controller -> mediaFactsOf(this, controller)?.let { controller.packageName to it } }.toMap()
    }
}

internal fun mediaFactsOf(context: Context, controller: MediaController): MediaFacts? {
    val metadata = controller.metadata ?: return null
    val state = controller.playbackState?.state ?: PlaybackState.STATE_NONE
    if (state == PlaybackState.STATE_NONE || state == PlaybackState.STATE_STOPPED || state == PlaybackState.STATE_ERROR) return null
    val playing = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
    fun text(vararg keys: String) = keys.firstNotNullOfOrNull { metadata.getText(it)?.toString()?.ifBlank { null } }.orEmpty()
    fun image(vararg keys: String): Bitmap? = keys.firstNotNullOfOrNull { metadata.getBitmap(it) }
    fun action(name: Int, key: Int, icon: TileActionIcon) = TileAction(context.getString(name), MediaKeyReceiver.intent(context, controller.packageName, key), icon)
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
