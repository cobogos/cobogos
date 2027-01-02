package org.cobogos.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

    private fun show() = compose.setContent { BriseTheme { SettingsScreen({ opened += it }) } }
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
        assertEquals(1, opened.size)
        back()
        compose.onNodeWithText("Display, Night").assertIsDisplayed()
        back()
        compose.onNodeWithText("Personalization").assertIsDisplayed()
    }

    @Test
    fun `a search with no result says so`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("zebra")
        compose.onNodeWithText("Nothing found").assertIsDisplayed()
    }

    @Test
    fun `every screen is asked of the app that has it`() = Category.entries.flatMap { it.sections.toList() }.flatMap { it.entries }.forEach { entry ->
        val intent = entry.screen.intent()
        assertEquals(entry.screen.toString(), true, intent.action != null || intent.component != null)
    }
}
