package org.cobogos.settings

import com.github.takahirom.roborazzi.captureRoboImage
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.CornerStyle
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class SettingsScreenshotTest(private val theme: Theme, private val corner: CornerStyle) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}_{1}")
        fun matrix() = Theme.entries.flatMap { theme -> CornerStyle.entries.map { arrayOf<Any>(theme, it) } }
    }

    private fun capture(name: String, category: Category?) =
        captureRoboImage("src/test/screenshots/${name}_${theme}_$corner.png".lowercase()) {
            BriseTheme(BrisePreferences(theme = theme, corner = corner, motion = MotionLevel.Reduced)) { SettingsScreen({}, category) }
        }

    @Test fun root() = capture("root", null)
    @Test fun network() = capture("network", Category.Network)
}
