package org.cobogos.tiles

import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TilesTest {
    private val context = RuntimeEnvironment.getApplication()
    private val intent = PendingIntent.getActivity(context, 0, Intent("x"), PendingIntent.FLAG_IMMUTABLE)

    /** As content arrives in another process. */
    private fun sent(content: TileContent): TileContent? {
        val parcel = Parcel.obtain()
        parcel.writeBundle(content.toBundle())
        parcel.setDataPosition(0)
        return tileContentFrom(parcel.readBundle(null))
    }

    @Test
    fun `every template arrives as it was sent`() {
        val act = TileAction("Pause", intent, TileActionIcon.Pause)
        val all = listOf(
            TileContent.Icon,
            TileContent.Count(3),
            TileContent.Text(listOf("Ana: hi", "Bruno: hey"), 2),
            TileContent.Value("19°", "Clear sky"),
            TileContent.Value("", "Timer", endsAt = 5, action = act),
            TileContent.Media("Song", "Artist", playing = true, actions = listOf(act, act, act)),
            TileContent.Progress("Bench press", "Set 3 of 4", 0.5f, listOf(act)),
            TileContent.Rows(listOf(TileRow("Gym", "6 pm"))),
        )
        for (content in all) assertEquals(content, sent(content))
        assertEquals(TileTemplate.entries.toSet() - TileTemplate.Image, all.map { it.template }.toSet())
    }

    @Test
    fun `an image arrives, no larger than it needs to be`() {
        val image = sent(TileContent.Image(Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888), "Beach")) as TileContent.Image
        assertEquals("Beach", image.caption)
        assertEquals(720 to 360, image.image.width to image.image.height)
    }

    @Test
    fun `content is cut to what the system keeps`() {
        val text = sent(TileContent.Text(List(50) { "x".repeat(900) })) as TileContent.Text
        assertEquals(TILE_ROW_LIMIT, text.lines.size)
        assertTrue(text.lines.all { it.length == TILE_TEXT_LIMIT })
        val progress = sent(TileContent.Progress("a", "b", 7f, List(9) { TileAction("x", intent) })) as TileContent.Progress
        assertEquals(1f, progress.progress)
        assertEquals(TileTemplate.Progress.maxActions, progress.actions.size)
    }

    @Test
    fun `content that makes no sense is refused`() {
        assertNull(tileContentFrom(null))
        assertNull(tileContentFrom(Bundle()))
        assertNull(tileContentFrom(Bundle().apply { putString("template", "Fireworks") }))
        assertNull(tileContentFrom(Bundle().apply { putString("template", "Image"); putString("image", "not an image") }))
        assertNull(tileContentFrom(Bundle().apply { putString("template", "Text"); putInt("lines", 4) }))
    }

    @Test
    fun `where there is no tile service, nothing happens`() {
        val tiles = Tiles(context)
        assertEquals(0, tiles.version)
        assertEquals(false, tiles.supports(TileTemplate.Icon))
        assertEquals(TileResult.Unsupported, tiles.publish(TileContent.Count(1)))
        assertEquals(TileResult.Unsupported, tiles.clear())
    }

    @Test
    fun `the templates keep the sizes and actions the design gives them`() {
        assertEquals(setOf(TileSize.Wide, TileSize.Large), TileTemplate.List.sizes)
        assertEquals(setOf(TileSize.Medium, TileSize.Wide), TileTemplate.Progress.sizes)
        assertEquals(listOf(0, 0, 0, 1, 0, 3, 2, 0), TileTemplate.entries.map { it.maxActions })
    }
}
