package org.cobogos.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.cobogos.home.system.DarkMarks
import org.cobogos.home.system.darkMarks
import org.cobogos.home.system.darkReads
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WallpaperTest {
    /** A picture with one color at the top, one in the middle, and one at the bottom. */
    private fun picture(top: Int, middle: Int, bottom: Int): Bitmap = Bitmap.createBitmap(90, 200, Bitmap.Config.ARGB_8888).apply {
        val canvas = Canvas(this)
        listOf(top to 0f, middle to 40f, bottom to 160f).forEach { (color, from) -> canvas.drawRect(0f, from, 90f, 200f, Paint().apply { this.color = color }) }
    }

    @Test
    fun `each band of the wallpaper asks for its own marks`() {
        assertEquals(DarkMarks(top = true, bottom = false), darkMarks(picture(Color.WHITE, Color.BLACK, Color.BLACK)))
        assertEquals(DarkMarks(top = false, bottom = true), darkMarks(picture(Color.BLACK, Color.WHITE, Color.WHITE)))
    }

    @Test
    fun `over a mixed band, the marks are the ones read over more of it`() {
        val cream = Color.rgb(250, 230, 190)
        val night = Color.rgb(20, 10, 8)
        assertTrue(darkReads(IntArray(10) { if (it < 7) cream else night }))
        assertFalse(darkReads(IntArray(10) { if (it < 3) cream else night }))
    }
}
