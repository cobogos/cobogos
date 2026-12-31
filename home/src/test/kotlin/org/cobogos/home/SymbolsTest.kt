package org.cobogos.home

import android.graphics.Bitmap
import android.graphics.Color
import java.io.FileNotFoundException
import java.util.zip.DeflaterInputStream
import org.cobogos.home.apps.SYMBOL_PIXELS
import org.cobogos.home.apps.SymbolSet
import org.cobogos.home.apps.trimmed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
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

    private fun set(vararg lines: String) = SymbolSet { DeflaterInputStream(lines.joinToString("\n", postfix = "\n").byteInputStream()) }

    @Test
    fun `an app finds its symbol by its screen, or by its package when there is one answer`() {
        val set = set("I\tring\tS12,r,r,M96 24a72 72 0 1 0 0.1 0z", "I\tdot\tFM90 90h12v12h-12z", "C\torg.a/org.a.Main\tring", "C\torg.b/org.b.One\tring", "C\torg.b/org.b.Two\tdot")
        val center = SYMBOL_PIXELS / 2
        assertEquals(Color.TRANSPARENT, set.symbolOf("org.a", "org.a.Renamed")!!.getPixel(center, center))
        assertEquals(Color.WHITE, set.symbolOf("org.b", "org.b.Two")!!.getPixel(center, center))
        assertNull(set.symbolOf("org.b", "org.b.Three"))
        assertNull(set.symbolOf("org.c", "org.c.Main"))
    }

    @Test
    fun `the bundled set can be read, and every kind of shape in it can be drawn`() {
        val set = SymbolSet { RuntimeEnvironment.getApplication().assets.open("lawnicons.pack") }
        assertNotNull(set.symbolOf("org.mozilla.firefox", "org.mozilla.firefox.App"))
        assertNotNull(set.symbolOf("org.videolan.vlc", "org.videolan.vlc.StartActivity"))
    }

    @Test
    fun `without its file there are no symbols, and nothing breaks`() = assertNull(SymbolSet { throw FileNotFoundException() }.symbolOf("a", "b"))
}
