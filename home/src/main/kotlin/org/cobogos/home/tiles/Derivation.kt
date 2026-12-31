package org.cobogos.home.tiles

import android.graphics.Bitmap
import org.cobogos.tiles.TileAction
import org.cobogos.tiles.TileContent

/** What the system needs to know of a notification to make a Derived Tile of it. */
data class NotificationFacts(
    val key: String,
    val title: String,
    val text: String,
    val postedAt: Long,
    /** How many things it stands for, when it says so. */
    val number: Int = 0,
    /** From 0 to 1, when it shows something under way. */
    val progress: Float? = null,
    val ongoing: Boolean = false,
    /** Marked by its app as not to be shown to someone looking over a shoulder. */
    val sensitive: Boolean = false,
    /** The summary of a group stands for its children, which are counted by themselves. */
    val summary: Boolean = false,
    val actions: List<TileAction> = emptyList(),
)

/** What an app is playing. */
data class MediaFacts(val title: String, val artist: String, val artwork: Bitmap? = null, val playing: Boolean = false, val actions: List<TileAction> = emptyList())

/**
 * Makes the content of a Derived Tile from what Android already tells of an app. What is playing
 * comes first, then what is under way, then what is waiting to be read.
 */
fun derive(notifications: List<NotificationFacts>, media: MediaFacts?): TileContent {
    if (media != null && media.title.isNotBlank()) return TileContent.Media(media.title, media.artist, media.artwork, media.playing, media.actions)

    val underway = notifications.filter { it.progress != null }.maxByOrNull { it.postedAt }
    if (underway != null && !underway.sensitive) return TileContent.Progress(underway.title, underway.text, underway.progress ?: 0f, underway.actions)

    val children = notifications.filter { !it.ongoing && it.progress == null && !it.summary }
    val waiting = children.ifEmpty { notifications.filter { !it.ongoing && it.progress == null } }.sortedByDescending { it.postedAt }
    if (waiting.isEmpty()) return TileContent.Icon
    val count = waiting.sumOf { it.number.coerceAtLeast(1) }
    val lines = waiting.filterNot { it.sensitive }.map { listOf(it.title, it.text).filter(String::isNotBlank).joinToString(": ") }.filter { it.isNotBlank() }
    return if (lines.isEmpty()) TileContent.Count(count) else TileContent.Text(lines, count)
}

/**
 * How often an app may change its Tiles. It may use up a few changes at once, and gets them back with
 * time, so that a burst passes and a loop does not.
 */
class PublishLimit(private val burst: Int = 10, private val regain: Long = 5_000, private val now: () -> Long) {
    private class Budget(var left: Float, var at: Long)

    private val budgets = HashMap<String, Budget>()

    /** 0 when the change may be shown at once, or how long to wait for it, in milliseconds. */
    fun take(packageName: String): Long {
        val time = now()
        val budget = budgets.getOrPut(packageName) { Budget(burst.toFloat(), time) }
        budget.left = (budget.left + (time - budget.at).coerceAtLeast(0).toFloat() / regain).coerceAtMost(burst.toFloat())
        budget.at = time
        if (budget.left >= 1f) {
            budget.left -= 1f
            return 0
        }
        return ((1f - budget.left) * regain).toLong().coerceAtLeast(1)
    }
}
