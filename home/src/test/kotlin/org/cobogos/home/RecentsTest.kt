package org.cobogos.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.MotionLevel
import org.cobogos.home.recents.RecentTask
import org.cobogos.home.recents.RecentsScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class RecentsTest {
    @get:Rule val compose = createComposeRule()
    private var tasks by mutableStateOf(listOf("Notes", "Music", "Messages").mapIndexed { index, name -> RecentTask(index, Samples.app(name)) })
    private val log = mutableListOf<String>()
    private val near = mutableSetOf<Int>()

    private fun show(fromApp: Boolean, motion: MotionLevel = MotionLevel.Reduced) = compose.setContent {
        BriseTheme(BrisePreferences(motion = motion)) {
            RecentsScreen(tasks, fromApp, true, { log += "open ${it.app.name}" }, { log += "close ${it.app.name}"; tasks = tasks - it }, { log += "close all"; tasks = emptyList() }, { log += "info ${it.app.name}" }, { first, second -> log += "split ${first.app.name} and ${second.app.name}" }, { log += "leave" }, onNear = { task, isNear -> if (isNear) near += task.id else near -= task.id })
        }
    }

    private fun card(name: String) = compose.onNodeWithContentDescription("Open $name")

    @Test
    fun `from an app it rests on the one before, so a tap goes back to it`() {
        show(fromApp = true, MotionLevel.Full)
        card("Music").assertIsDisplayed().performClick()
        compose.waitForIdle()
        assertEquals(listOf("open Music"), log)
    }

    @Test
    fun `from home it rests on the newest`() {
        show(fromApp = false)
        card("Messages").assertIsDisplayed().performClick()
        assertEquals(listOf("open Messages"), log)
    }

    @Test
    fun `it rests on the newest also when the tasks come after the screen`() {
        val all = List(12) { RecentTask(it, Samples.app("App $it")) }
        tasks = emptyList()
        show(fromApp = false)
        compose.runOnIdle { tasks = all }
        card("App 11").assertIsDisplayed()
        assertEquals("only those near the screen are asked for a picture", true, near.size < 6 && 11 in near)
    }

    @Test
    fun `a card swiped up closes its app, and a short pull does not`() {
        show(fromApp = false)
        card("Messages").performTouchInput { swipeUp(startY = centerY, endY = centerY - height * 0.15f) }
        assertEquals(emptyList<String>(), log)
        card("Messages").performTouchInput { swipeUp() }
        compose.waitForIdle()
        assertEquals(listOf("close Messages"), log)
    }

    @Test
    fun `a held card has its options in place of close all, and another takes over with a tap`() {
        show(fromApp = false)
        card("Messages").performTouchInput { longClick() }
        compose.onAllNodesWithText("Close all").assertCountEquals(0)
        card("Music").performTouchInput { down(centerRight.copy(x = width - 4f)); up() }
        compose.onNodeWithText("Split screen").performClick()
        compose.onNodeWithText("Choose the other app").assertIsDisplayed()
        card("Messages").performClick()
        assertEquals(listOf("split Music and Messages"), log)
        card("Music").performTouchInput { down(centerRight.copy(x = width - 4f)); up() }
        compose.onNodeWithText("Choose the other app").assertIsDisplayed()
        compose.onNodeWithContentDescription("Open Messages").performTouchInput { down(topCenter.copy(y = -200f)); up() }
        compose.onNodeWithText("Close all").performClick()
        compose.onNodeWithText("No recent apps").assertIsDisplayed()
        compose.onAllNodesWithText("Close all").assertCountEquals(0)
    }
}
