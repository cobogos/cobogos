package org.cobogos.clock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalTime
import org.cobogos.brise.Brise
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.CornerStyle
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Theme
import org.cobogos.clock.ring.RingScreen
import org.cobogos.clock.ui.ALARMS
import org.cobogos.clock.ui.AlarmEditor
import org.cobogos.clock.ui.ClockScreen
import org.cobogos.clock.ui.LengthPicker
import org.cobogos.clock.ui.STOPWATCH
import org.cobogos.clock.ui.TIMER
import org.cobogos.clock.ui.WORLD
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class ClockScreenshotTest(private val theme: Theme, private val corner: CornerStyle) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}_{1}")
        fun matrix() = Theme.entries.flatMap { theme -> CornerStyle.entries.map { arrayOf<Any>(theme, it) } }
    }

    private val time = FakeTime()
    private val model = ClockModel(MemoryStorage(), FakeWakeups(), time)

    private fun capture(name: String, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/${name}_${theme}_$corner.png".lowercase()) {
            BriseTheme(BrisePreferences(theme = theme, corner = corner, motion = MotionLevel.Reduced)) { Box(Modifier.fillMaxSize().background(Brise.tokens.colorBackground)) { content() } }
        }

    private fun section(name: String, page: Int) = capture(name) { ClockScreen(model, time, rememberPagerState(page) { 4 }) }

    @Test fun alarms() {
        model.save(Alarm(1, 6, 30, WORK_DAYS))
        model.save(Alarm(2, 9, 0, WEEKEND, on = false))
        model.save(Alarm(3, 22, 15, label = "Padaria"))
        model.later(Sounding.Alarm(3))
        section("alarms", ALARMS)
    }

    @Test fun world() {
        model.addCity("America/Recife")
        model.addCity("Asia/Tokyo")
        section("world", WORLD)
    }

    @Test fun lengths() = section("lengths", TIMER)

    @Test fun timer() {
        model.startTimer(300_000)
        time.pass(100_000)
        model.holdTimer()
        section("timer", TIMER)
    }

    @Test fun stopwatch() {
        model.startStopwatch()
        time.pass(61_230)
        model.lap()
        time.pass(32_500)
        model.stopStopwatch()
        section("stopwatch", STOPWATCH)
    }

    @Test fun editor() = capture("editor") { AlarmEditor(Alarm(1, 6, 30, WORK_DAYS), known = true, {}, {}) }

    @Test fun length() = capture("length") { LengthPicker {} }

    @Test fun ringing() = capture("ringing") { RingScreen(Sounding.Alarm(1), "", LocalTime.of(6, 30)) {} }
}
