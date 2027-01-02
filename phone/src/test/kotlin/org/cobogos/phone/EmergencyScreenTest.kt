package org.cobogos.phone

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import org.cobogos.brise.BriseTheme
import org.cobogos.phone.ui.EmergencyScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EmergencyScreenTest {
    @get:Rule val compose = createComposeRule()
    private val asked = mutableListOf<String>()

    private fun show() = compose.setContent { BriseTheme { EmergencyScreen(HELP, FakeEmergencyAsks(asked)) } }
    private fun touch(text: String) = compose.onNode(hasText(text, substring = true) and hasClickAction()).performClick()
    private fun write(number: String) = number.forEach { key -> compose.onNode(hasText(key.toString()) and hasClickAction()).performClick() }

    @Test
    fun `a block calls only at the second touch`() {
        show()
        touch("190")
        assertEquals(emptyList<String>(), asked)
        touch("190")
        assertEquals(listOf("call 190 true"), asked)
    }

    @Test
    fun `a block forgets the first touch`() {
        show()
        touch("190")
        compose.mainClock.advanceTimeBy(5000)
        touch("190")
        assertEquals(emptyList<String>(), asked)
    }

    @Test
    fun `touching another block does not call it`() {
        show()
        touch("190")
        touch("192")
        assertEquals(emptyList<String>(), asked)
    }

    @Test
    fun `an emergency number that is written is called at once`() {
        show()
        write("112")
        touch("Call")
        assertEquals(listOf("key 1", "key 1", "key 2", "call 112 false"), asked)
    }

    @Test
    fun `any other number is refused, in words`() {
        show()
        write("555")
        touch("Call")
        assertEquals(listOf("key 5", "key 5", "key 5"), asked)
        compose.onNodeWithText("Only emergency numbers can be called here").assertIsDisplayed()
    }

    @Test
    fun `the keys do not move when a number is refused`() {
        show()
        val place = { compose.onNode(hasText("5") and hasClickAction()).getUnclippedBoundsInRoot() }
        val before = place()
        write("555")
        assertEquals(before, place())
        touch("Call")
        assertEquals(before, place())
    }

    @Test
    fun `what a block asks fits beside two others`() {
        show()
        touch("192")
        compose.onNode(hasText("Touch again"), useUnmergedTree = true).assertWhole()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h760dp-xhdpi")
    fun `in Portuguese it takes two lines, and the keys do not move`() {
        show()
        val place = { compose.onNode(hasText("5") and hasClickAction()).getUnclippedBoundsInRoot() }
        val before = place()
        touch("192")
        assertEquals(before, place())
        compose.onNode(hasText("Toque de novo"), useUnmergedTree = true).assertWhole()
    }

    @Test
    fun `a block grows with larger text`() {
        RuntimeEnvironment.setFontScale(1.5f)
        show()
        touch("192")
        compose.onNode(hasText("Touch again"), useUnmergedTree = true).assertWhole()
    }

    private fun SemanticsNodeInteraction.assertWhole() {
        val drawn = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(drawn) }
        val text = drawn.single()
        // Not hasVisualOverflow: it also compares the width with all that was offered, which a short text does not fill.
        assertFalse(text.didOverflowHeight || text.isLineEllipsized(text.lineCount - 1))
    }
}
