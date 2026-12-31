package org.cobogos.home

import android.graphics.Bitmap
import android.graphics.Color
import org.cobogos.home.apps.trimmed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class SymbolsTest {
    private val empty get() = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)

    @Test
    fun `the margin an app leaves around its symbol is cut, and the shape is kept`() {
        val symbol = empty.apply { for (x in 40 until 60) for (y in 45 until 55) setPixel(x, y, Color.WHITE) }
        val result = trimmed(symbol)
        assertEquals(20 to 20, result.width to result.height)
        assertEquals(Color.TRANSPARENT, result.getPixel(0, 4))
        assertEquals(Color.WHITE, result.getPixel(0, 5))
        assertEquals(Color.WHITE, result.getPixel(19, 14))
    }

    @Test
    fun `an empty symbol is left as it is`() = empty.let { assertSame(it, trimmed(it)) }
}
