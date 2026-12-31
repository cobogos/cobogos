package org.cobogos.tiles

import android.app.PendingIntent
import android.graphics.Bitmap
import android.os.Bundle

/*
 * The form tile content travels in. Only what the platform itself defines crosses between processes,
 * so an app and a system built at different times still understand each other. A key is never reused
 * with another meaning.
 */

/** The longest text the system keeps of any one field. */
const val TILE_TEXT_LIMIT = 200

/** The most lines, or rows, the system keeps. */
const val TILE_ROW_LIMIT = 10

/** The longest side of an image, in pixels. The library shrinks a larger one before sending it. */
const val TILE_IMAGE_LIMIT = 720

fun TileContent.toBundle(): Bundle = Bundle().also { out ->
    out.putString("template", template.name)
    when (this) {
        TileContent.Icon -> Unit
        is TileContent.Count -> out.putInt("count", count)
        is TileContent.Text -> {
            out.putStringArray("lines", lines.take(TILE_ROW_LIMIT).map { it.take(TILE_TEXT_LIMIT) }.toTypedArray())
            out.putInt("count", count)
        }
        is TileContent.Value -> {
            out.putString("value", value.take(TILE_TEXT_LIMIT))
            out.putString("label", label.take(TILE_TEXT_LIMIT))
            endsAt?.let { out.putLong("endsAt", it) }
        }
        is TileContent.Image -> {
            out.putParcelable("image", image.shrunk())
            out.putString("caption", caption?.take(TILE_TEXT_LIMIT))
        }
        is TileContent.Media -> {
            out.putString("title", title.take(TILE_TEXT_LIMIT))
            out.putString("artist", artist.take(TILE_TEXT_LIMIT))
            out.putParcelable("image", artwork?.shrunk())
            out.putBoolean("playing", playing)
        }
        is TileContent.Progress -> {
            out.putString("label", label.take(TILE_TEXT_LIMIT))
            out.putString("step", step.take(TILE_TEXT_LIMIT))
            out.putFloat("progress", progress)
        }
        is TileContent.Rows -> {
            val kept = rows.take(TILE_ROW_LIMIT)
            out.putStringArray("titles", kept.map { it.title.take(TILE_TEXT_LIMIT) }.toTypedArray())
            out.putStringArray("details", kept.map { it.detail.take(TILE_TEXT_LIMIT) }.toTypedArray())
        }
    }
    if (actions.isNotEmpty()) {
        out.putParcelableArray("actions", actions.take(template.maxActions).map { action ->
            Bundle().apply {
                putString("label", action.label.take(TILE_TEXT_LIMIT))
                putString("icon", action.icon?.name)
                putParcelable("intent", action.intent)
            }
        }.toTypedArray())
    }
}

/** Reads content back. What cannot be understood gives null: nothing from another app is trusted to be well formed. */
fun tileContentFrom(bundle: Bundle?): TileContent? = try {
    bundle?.apply { classLoader = TileContent::class.java.classLoader }?.let(::read)
} catch (_: RuntimeException) {
    null
}

private fun read(from: Bundle): TileContent? {
    val template = TileTemplate.entries.find { it.name == from.getString("template") } ?: return null
    fun text(key: String) = from.getString(key).orEmpty().take(TILE_TEXT_LIMIT)
    fun texts(key: String) = from.getStringArray(key).orEmpty().take(TILE_ROW_LIMIT).map { it.orEmpty().take(TILE_TEXT_LIMIT) }

    @Suppress("DEPRECATION") // The typed form does not exist on every version this library runs on.
    fun image(): Bitmap? = (from.getParcelable("image") as? Bitmap)?.takeUnless { it.isRecycled }?.shrunk()
    val actions = readActions(from).take(template.maxActions)
    return when (template) {
        TileTemplate.Icon -> TileContent.Icon
        TileTemplate.Count -> TileContent.Count(from.getInt("count").coerceAtLeast(0))
        TileTemplate.Text -> TileContent.Text(texts("lines").filter { it.isNotBlank() }, from.getInt("count").coerceAtLeast(0)).takeIf { it.lines.isNotEmpty() }
        TileTemplate.Value -> TileContent.Value(text("value"), text("label"), if (from.containsKey("endsAt")) from.getLong("endsAt") else null, actions.firstOrNull())
        TileTemplate.Image -> image()?.let { TileContent.Image(it, from.getString("caption")?.take(TILE_TEXT_LIMIT)) }
        TileTemplate.Media -> TileContent.Media(text("title"), text("artist"), image(), from.getBoolean("playing"), actions)
        TileTemplate.Progress -> TileContent.Progress(text("label"), text("step"), from.getFloat("progress").let { if (it.isNaN()) 0f else it.coerceIn(0f, 1f) }, actions)
        TileTemplate.List -> TileContent.Rows(texts("titles").zip(texts("details"), ::TileRow)).takeIf { it.rows.isNotEmpty() }
    }
}

@Suppress("DEPRECATION")
private fun readActions(from: Bundle): List<TileAction> = from.getParcelableArray("actions").orEmpty().mapNotNull { item ->
    val action = item as? Bundle ?: return@mapNotNull null
    val icon = TileActionIcon.entries.find { it.name == action.getString("icon") }
    TileAction(action.getString("label").orEmpty().take(TILE_TEXT_LIMIT), action.getParcelable("intent") as? PendingIntent, icon)
}

private fun Bitmap.shrunk(): Bitmap {
    val longest = maxOf(width, height)
    if (longest <= TILE_IMAGE_LIMIT) return this
    val scale = TILE_IMAGE_LIMIT.toFloat() / longest
    return Bitmap.createScaledBitmap(this, (width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1), true)
}
