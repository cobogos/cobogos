package org.cobogos.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
import org.cobogos.brise.Brise
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.CornerStyle
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Theme
import org.cobogos.phone.ui.CallScreen
import org.cobogos.phone.ui.EmergencyScreen
import org.cobogos.phone.ui.KEYPAD
import org.cobogos.phone.ui.PEOPLE
import org.cobogos.phone.ui.PersonEditor
import org.cobogos.phone.ui.PersonPage
import org.cobogos.phone.ui.PhoneScreen
import org.cobogos.phone.ui.RECENT
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class PhoneScreenshotTest(private val theme: Theme, private val corner: CornerStyle) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}_{1}")
        fun matrix() = Theme.entries.flatMap { theme -> CornerStyle.entries.map { arrayOf<Any>(theme, it) } }
    }

    private fun capture(name: String, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/${name}_${theme}_$corner.png".lowercase()) {
            BriseTheme(BrisePreferences(theme = theme, corner = corner, motion = MotionLevel.Reduced)) { content() }
        }

    private fun section(name: String, page: Int, dialed: String = "") = capture(name) { PhoneScreen(SAMPLE, FakeAsks(), rememberPagerState(page) { 3 }, dialed, {}, TODAY, ZONE) }

    private fun page(name: String, content: @Composable () -> Unit) = capture(name) { Box(Modifier.background(Brise.tokens.colorBackground)) { content() } }

    private fun call(name: String, vararg calls: Call) {
        val model = CallModel().apply { calls.forEach(::put); sound(muted = true, speaker = false) }
        capture(name) { CallScreen(model.calls.value, model, { NOW }) {} }
    }

    @Test fun recent() = section("recent", RECENT)
    @Test fun keypad() = section("keypad", KEYPAD, "81555001")
    @Test fun unknown() = section("unknown", KEYPAD, "8133330000")
    @Test fun people() = section("people", PEOPLE)
    @Test fun person() = page("person") { PersonPage(SAMPLE.people!![0], "", FakeAsks()) {} }
    @Test fun editor() = page("editor") { PersonEditor(SAMPLE.people!![0], "", {}) {} }
    @Test fun emergency() = capture("emergency") { EmergencyScreen(HELP, FakeEmergencyAsks(), "112") }
    @Test fun incoming() = call("incoming", Call(1, "81 5550 0142", "Ana", Stage.Incoming))
    @Test fun active() = call("active", Call(1, "81 5550 0142", "Ana", Stage.Active, NOW.minusSeconds(127)), Call(2, "81 5550 0177", "Bruno", Stage.Held))
}
