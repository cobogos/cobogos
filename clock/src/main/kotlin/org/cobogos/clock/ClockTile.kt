package org.cobogos.clock

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.format.TextStyle
import java.util.concurrent.Executors
import org.cobogos.clock.ui.locale
import org.cobogos.clock.ui.spell
import org.cobogos.tiles.TileAction
import org.cobogos.tiles.TileActionIcon
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileReceiver
import org.cobogos.tiles.Tiles

/** What the Tile of Clock shows: the timer while there is one, and then the next alarm. Home counts, so nothing runs here. */
class ClockTile(private val context: Context) {
    // Home answers from another process, and nobody waits for it. One thread keeps the newest for last.
    private val publisher by lazy { Executors.newSingleThreadExecutor() }

    fun show(glance: Glance) = publisher.execute {
        val tiles = Tiles(context)
        val content = context.tileContent(glance)
        if (content == null) tiles.clear() else tiles.publish(content)
    }
}

internal fun Context.tileContent(glance: Glance): TileContent? = when (glance) {
    is Glance.Running -> TileContent.Value("", getString(R.string.timer), glance.endsAt.toEpochMilli(), hold(R.string.pause, TileActionIcon.Pause))
    is Glance.Paused -> TileContent.Value(spellTimer(glance.left), getString(R.string.paused), action = hold(R.string.resume, TileActionIcon.Play))
    is Glance.Next -> TileContent.Value(
        spell(glance.at.hour, glance.at.minute),
        // The day, and not "tomorrow", which would be wrong when tomorrow comes.
        getString(R.string.alarm_on, glance.at.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)),
    )
    Glance.Nothing -> null
}

private fun Context.hold(name: Int, icon: TileActionIcon) =
    TileAction(getString(name), PendingIntent.getBroadcast(this, 0, Intent(this, HoldReceiver::class.java), PendingIntent.FLAG_IMMUTABLE), icon)

/** Pause and Resume, from the Tile. */
class HoldReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // A timer that has ended is answered where it sounds.
        if (!context.clock.sounds(Sounding.Timer)) context.clock.holdTimer()
    }
}

/** A Tile that has just begun to be seen has nothing of the app yet. */
class SeenReceiver : TileReceiver() {
    override fun onSeen(context: Context, tile: String?, seen: Boolean) {
        if (seen) context.clock.schedule()
    }
}
