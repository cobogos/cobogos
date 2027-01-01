package org.cobogos.brise

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class BlocksTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `a wheel turns with the finger, and a screen reader can set it`() {
        var hour by mutableIntStateOf(6)
        compose.setContent { BriseTheme(BrisePreferences(motion = MotionLevel.Reduced)) { Wheel(List(24) { "$it" }, hour, { hour = it }, "Hour") } }
        val wheel = compose.onNodeWithContentDescription("Hour")
        wheel.performTouchInput { swipeUp() }
        compose.waitForIdle()
        assertTrue("turned to $hour", hour > 6)
        wheel.performSemanticsAction(SemanticsActions.SetProgress) { it(23f) }
        compose.waitForIdle()
        assertEquals(23, hour)
    }

    @Test
    fun `several may be chosen at once`() {
        var chosen by mutableStateOf(setOf(1))
        compose.setContent { BriseTheme { Several(listOf(Triple(1, "M", "Monday"), Triple(2, "T", "Tuesday")), chosen, { chosen = it }) } }
        compose.onNodeWithContentDescription("Tuesday").assertIsOff().performClick().assertIsOn()
        compose.onNodeWithContentDescription("Monday").assertIsOn().performClick()
        assertEquals(setOf(2), chosen)
    }

    @Test
    fun `the phone says its theme, accent, and corners through Android`() {
        for (corner in CornerStyle.entries) for (accent in Accent.entries) {
            val chosen = BrisePreferences(theme = Theme.Light, accent = accent, corner = corner).resolve()
            val found = preferencesOf(dark = false, chosen.colorAccentFill.toArgb(), chosen.radiusControl.value, still = true)!!
            assertEquals(listOf(Theme.Light, accent, corner, MotionLevel.Reduced), listOf(found.theme, found.accent, found.corner, found.motion))
        }
        assertNull("an Android without Brise", preferencesOf(dark = true, 0xFF6750A4.toInt(), 20f, still = false))
    }
}
