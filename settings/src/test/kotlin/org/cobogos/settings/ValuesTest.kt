package org.cobogos.settings

import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ValuesTest {
    private val app = RuntimeEnvironment.getApplication()

    @Test
    fun `every scale ends where Android does`() {
        assertEquals(listOf("1", "255"), listOf(0f, 1f).map(Scale.Light::value))
        assertEquals(listOf("0.85", "2.0"), listOf(0f, 1f).map(Scale.Text::value))
        assertEquals(listOf("4082", "2596"), listOf(0f, 1f).map(Scale.Warmth::value))
    }

    @Test
    fun `a slider stays where it was left`() {
        for (share in listOf(0.2f, 0.5f, 0.7f, 0.9f)) for (scale in listOf(Scale.Light, Scale.Warmth)) assertEquals("$scale $share", share, scale.share(scale.value(share)), 0.02f)
    }

    @Test
    fun `dark tones have more of the slider`() = assertTrue(Scale.Light.value(0.5f).toInt() < 30)

    @Test
    fun `a size no step has is at the nearest one`() = assertEquals(Scale.Text.share("1.15"), Scale.Text.share("1.2"), 0f)

    @Test
    fun `a change shows at once, and only the last one is written`() {
        val values = PhoneValues(app)
        values[Key.Timeout] = "30000"
        values[Key.Timeout] = "300000"
        assertEquals("300000", values[Key.Timeout])
        values.write()
        assertEquals("300000", Settings.System.getString(app.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT))
    }
}
