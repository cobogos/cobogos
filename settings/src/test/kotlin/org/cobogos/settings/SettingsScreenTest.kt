package org.cobogos.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import org.cobogos.brise.BriseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class SettingsScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<Screen>()
    private val values = FakeValues()

    private fun show() = compose.setContent { BriseTheme { SettingsScreen({ opened += it }, values) } }
    private fun back() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun `a category opens, a setting opens its screen, and back returns`() {
        show()
        compose.onNodeWithText("Network").performClick()
        compose.onNodeWithText("Wi-Fi networks").performClick()
        assertEquals(listOf<Screen>(Screen.Lineage("android.settings.NETWORK_PROVIDER_SETTINGS")), opened)
        back()
        compose.onNodeWithText("Personalization").assertIsDisplayed()
    }

    @Test
    fun `what is found opens the section it is in, and the search stays`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("night l")
        compose.onNodeWithText("Night light").performClick()
        compose.onNodeWithText("Night light").performClick()
        assertEquals("1", values[Key.Night])
        back()
        compose.onAllNodesWithText("Display, Night").onFirst().assertIsDisplayed()
        back()
        compose.onNodeWithText("Personalization").assertIsDisplayed()
    }

    private fun open(category: String, section: String? = null) {
        show()
        compose.onNodeWithText(category).performClick()
        section?.let { compose.onNodeWithText(it).performClick() }
    }

    @Test
    fun `a control changes the value where it is, and back`() {
        open("Display")
        compose.onNodeWithText("Turn with the phone").performClick()
        assertEquals("1", values[Key.Rotation])
        compose.onNodeWithText("Turn with the phone").performClick()
        assertEquals("0", values[Key.Rotation])
        compose.onNodeWithText("5 min").performClick()
        assertEquals("300000", values[Key.Timeout])
        compose.onNodeWithText("5 min").assertIsSelected()
    }

    @Test
    fun `the phone takes the size of the text only once it rests`() {
        open("Display", "Text")
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Text size").performSemanticsAction(SemanticsActions.SetProgress) { it(1f) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(100)
        assertEquals("1.0", values[Key.TextSize])
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        assertEquals("2.0", values[Key.TextSize])
    }

    @Test
    fun `what the phone cannot do is not there`() {
        values.missing += Key.BrightnessAuto
        open("Display")
        compose.onNodeWithText("Automatic brightness").assertDoesNotExist()
        compose.onNodeWithText("Turn with the phone").assertIsDisplayed()
    }

    @Test
    fun `a search with no result says so`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("zebra")
        compose.onNodeWithText("Nothing found").assertIsDisplayed()
    }

    @Test
    fun `every screen is asked of the app that has it`() = Category.entries.flatMap { it.sections.toList() }.flatMap { it.entries }.filterIsInstance<Opens>().forEach { entry ->
        val intent = entry.screen.intent()
        assertEquals(entry.screen.toString(), true, intent.action != null || intent.component != null)
    }
}
