package org.cobogos.brise

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.longClick
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class ComponentsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `the preferences choose the tokens`() {
        val tokens = BrisePreferences(theme = Theme.Light, corner = CornerStyle.Classic, accent = Accent.Mare, density = GridDensity.Six, tileOpacity = 0.4f).resolve()
        assertEquals(tokens.colorPaletteMareFill, tokens.colorAccentFill)
        assertEquals(0.dp, tokens.radiusSurface)
        assertEquals(tokens.colorNeutralWarmWhite, tokens.colorBackground)
        assertEquals(0.4f, tokens.tileOpacity)
        assertEquals(6, tokens.gridUnits.toInt())
        assertEquals(0.85f, BrisePreferences().resolve().tileOpacity)
        val inside = BrisePreferences(wallpaperPlace = WallpaperPlace.Inside, tileOpacity = 0.4f)
        assertEquals("each place has an opacity of its own", 0.5f, inside.resolve().tileOpacity)
        assertEquals(0.1f, inside.copy(tileOpacityInside = 0.1f).resolve().tileOpacity)
    }

    @Test
    fun `every touch target is tall enough`() {
        compose.setContent { BriseTheme { Toggle("Wi-Fi", false, {}) } }
        compose.onNodeWithText("Wi-Fi", useUnmergedTree = false).assertHeightIsAtLeast(44.dp)
    }

    @Test
    fun `a toggle answers a tap anywhere on its row`() {
        var on by mutableStateOf(false)
        compose.setContent { BriseTheme { Toggle("Wi-Fi", on, { on = it }) } }
        compose.onNodeWithText("Wi-Fi").performClick().assertIsOn()
    }

    @Test
    fun `a slider follows the finger, and a screen reader can set it`() {
        var value by mutableFloatStateOf(0.5f)
        compose.setContent { BriseTheme { Slider(value, { value = it }, "Brightness") } }
        val slider = compose.onNodeWithContentDescription("Brightness")
        slider.performTouchInput { swipeRight() }
        assertEquals(1f, value)
        slider.performTouchInput { swipeLeft() }
        assertEquals(0f, value)
        slider.performSemanticsAction(SemanticsActions.SetProgress) { it(0.25f) }
        assertEquals(0.25f, value)
    }

    @Test
    fun `holding is told apart from tapping`() {
        val log = mutableListOf<String>()
        compose.setContent { BriseTheme { Text("Tile", Modifier.pressable({ log += "tap" }, onHold = { log += "hold" })) } }
        compose.onNodeWithText("Tile").performClick()
        compose.onNodeWithText("Tile").performTouchInput { longClick() }
        assertEquals(listOf("tap", "hold"), log)
    }

    @Test
    fun `a pivot with a long list makes only the rows in sight, and folds its title as it scrolls`() {
        val made = mutableSetOf<Int>()
        compose.setContent {
            BriseTheme {
                Pivot("people", listOf(PivotSection.list(BriseIcons.Contact, "People") { items(1000) { made += it; Text("Person $it") } }, PivotSection(BriseIcons.Clock, "Recent") {}))
            }
        }
        // The sections go up as the title shrinks.
        fun tabs() = compose.onNodeWithText("Recent").fetchSemanticsNode().boundsInRoot.top
        compose.waitForIdle()
        assertTrue("made ${made.size}", made.size in 5..60)
        val before = tabs()
        compose.onRoot().performTouchInput { swipeUp() }
        compose.waitForIdle()
        assertTrue("the sections went from $before to ${tabs()}", tabs() < before - 20)
    }

    @Test
    fun `a pivot changes section by swiping and by its tabs`() {
        lateinit var state: PagerState
        compose.setContent { BriseTheme { state = rememberPagerState { 4 }; Pivot("sounds", samplePivot(), state = state) } }
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(1, state.currentPage)
        compose.onNodeWithText("Colors").assertIsSelected()
        compose.onNodeWithText("Sounds").performClick()
        compose.waitForIdle()
        assertEquals(3, state.currentPage)
    }

    @Test
    fun `a section of a pivot runs only while it is in sight`() {
        val sections = arrayOfNulls<Lifecycle>(3)
        val pages = List(3) { n -> PivotSection(BriseIcons.Bell, "$n") { sections[n] = LocalLifecycleOwner.current.lifecycle } }
        fun runs() = sections.map { it?.currentState?.isAtLeast(Lifecycle.State.STARTED) == true }
        compose.setContent { BriseTheme { Pivot("sounds", pages) } }
        compose.runOnIdle { assertEquals(listOf(true, false, false), runs()) }
        compose.onRoot().performTouchInput { down(center); moveBy(Offset(-width / 3f, 0f)) }
        compose.runOnIdle { assertEquals("half way, both are in sight", listOf(true, true, false), runs()) }
        compose.onRoot().performTouchInput { moveBy(Offset(-width / 3f, 0f)); up() }
        compose.runOnIdle { assertEquals(listOf(false, true, false), runs()) }
    }

    @Test
    fun `a pivot has at most four sections`() {
        assertThrows(IllegalArgumentException::class.java) {
            compose.setContent { BriseTheme { Pivot("x", samplePivot() + samplePivot()) } }
        }
    }

    @Test
    fun `the title of a pivot follows the finger, or changes at once with reduced motion`() {
        assertEquals(0.5f, foldedBy(50f, 100f, MotionLevel.Full))
        assertEquals(0f, foldedBy(50f, 100f, MotionLevel.Reduced))
        assertEquals(1f, foldedBy(120f, 100f, MotionLevel.Reduced))
        assertEquals(0f, foldedBy(10f, 0f, MotionLevel.Full))
    }

    @Test
    fun `every icon can be drawn`() {
        compose.setContent { BriseTheme { BriseIcons.all.forEach { Icon(it, Modifier.size(24.dp)) } } }
        assertTrue(BriseIcons.all.size > 50)
    }
}
