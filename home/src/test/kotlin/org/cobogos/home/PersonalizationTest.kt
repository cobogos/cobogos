package org.cobogos.home

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.MotionLevel
import org.cobogos.home.personal.PersonalizationScreen
import org.cobogos.home.personal.isHomeScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class PersonalizationTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = RuntimeEnvironment.getApplication()

    private fun show(onUseAsHome: (() -> Unit)?) = compose.setContent {
        BriseTheme(BrisePreferences(motion = MotionLevel.Reduced)) { PersonalizationScreen(BrisePreferences(), {}, {}, {}, onUseAsHome) }
    }

    @Test fun `another launcher in charge brings the way to change it`() {
        var asked = 0
        show { asked++ }
        compose.onNodeWithText("Use as home screen").performClick()
        assertEquals(1, asked)
    }

    @Test fun `once Home is in charge there is nothing to ask`() {
        show(null)
        compose.onAllNodesWithText("Use as home screen").assertCountEquals(0)
    }

    @Test fun `only the image offers the transparency of the Action Center`() {
        var inImage by mutableStateOf(false)
        compose.setContent { BriseTheme(BrisePreferences(motion = MotionLevel.Reduced)) { PersonalizationScreen(BrisePreferences(), {}, {}, {}, inImage = inImage) } }
        compose.onAllNodesWithText("Action center transparency").assertCountEquals(0)
        inImage = true
        compose.onNodeWithText("Action center transparency").assertExists()
    }

    @Test fun `the slider of the Action Center covers only what stays legible`() {
        var preferences by mutableStateOf(BrisePreferences(motion = MotionLevel.Reduced))
        compose.setContent { BriseTheme(preferences) { PersonalizationScreen(preferences, { preferences = it(preferences) }, {}, {}, inImage = true) } }
        val slider = compose.onNodeWithContentDescription("Action center transparency")
        slider.performScrollTo().assertRangeInfoEquals(ProgressBarRangeInfo(0f, 0f..1f))
        slider.performSemanticsAction(SemanticsActions.SetProgress) { it(1f) }
        assertEquals(0.86f, preferences.actionCenterOpacity!!, 0.001f)
        compose.onNodeWithText("100%").assertExists()
    }

    /** A finger lands, trembles, and leaves the straight line. Each step is (across, down) in pixels. */
    private fun slide(vararg steps: Pair<Float, Float>): Float {
        var preferences by mutableStateOf(BrisePreferences(motion = MotionLevel.Reduced))
        compose.setContent {
            BriseTheme(preferences) { PersonalizationScreen(preferences, { preferences = it(preferences) }, {}, {}, pages = rememberPagerState(2) { 3 }) }
        }
        // The screen is drawn again between two steps, as on a phone: each one changes the tokens.
        val slider = compose.onNodeWithContentDescription("Tile transparency")
        slider.performTouchInput { down(center) }
        for ((across, down) in steps) {
            compose.waitForIdle()
            slider.performTouchInput { moveBy(Offset(across, down)) }
        }
        slider.performTouchInput { up() }
        compose.waitForIdle()
        return 1 - preferences.tileOpacity!!
    }

    @Test fun `the transparency follows a finger that goes straight`() = assertTrue(slide(*Array(20) { -8f to 0f }) < 0.35f)

    @Test fun `the transparency follows a finger that starts by trembling`() = assertTrue(slide(0f to 3f, 0f to 3f, *Array(20) { -8f to 1f }) < 0.35f)

    @Test fun `the transparency follows a finger that drifts down`() = assertTrue(slide(*Array(20) { -8f to 6f }) < 0.35f)

    @Test fun `the transparency follows a finger that comes down first`() = assertTrue(slide(*Array(4) { 0f to 5f }, *Array(20) { -8f to 0f }) < 0.35f)

    @Test fun `the phone says which launcher is in charge`() {
        for ((name, ours) in listOf("com.example.launcher" to false, context.packageName to true)) {
            val home = ResolveInfo().apply { activityInfo = ActivityInfo().apply { packageName = name; this.name = "Launcher" } }
            @Suppress("DEPRECATION")
            shadowOf(context.packageManager).setResolveInfosForIntent(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), listOf(home))
            assertEquals(name, ours, context.isHomeScreen())
        }
    }
}
