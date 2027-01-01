package org.cobogos.phone

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import java.time.Instant
import org.cobogos.brise.BriseTheme
import org.cobogos.phone.ui.CallScreen
import org.cobogos.phone.ui.KEYPAD
import org.cobogos.phone.ui.Known
import org.cobogos.phone.ui.PEOPLE
import org.cobogos.phone.ui.PhoneScreen
import org.cobogos.phone.ui.RECENT
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class PhoneScreenTest {
    @get:Rule val compose = createComposeRule()

    private val asked = mutableListOf<String>()
    private var dialed by mutableStateOf("")

    private fun show(page: Int, known: Known = SAMPLE) = compose.setContent {
        BriseTheme { PhoneScreen(known, FakeAsks(asked), rememberPagerState(page) { 3 }, dialed, { dialed = it }, TODAY, ZONE) }
    }

    @Test
    fun `touching a name opens the person, and only the button calls`() {
        show(RECENT)
        compose.onNodeWithText("Ana").performClick()
        compose.onNodeWithText("Message").assertIsDisplayed()
        assertEquals(emptyList<String>(), asked)
        compose.onNodeWithText("Call").performClick()
        assertEquals(listOf("call 81 5550 0142"), asked)
    }

    @Test
    fun `the button of a line calls it`() {
        show(RECENT)
        compose.onNodeWithContentDescription("Call Ana").performClick()
        assertEquals(listOf("call 8155500142"), asked)
    }

    @Test
    fun `the keys write, the person is offered, and erase goes back`() {
        show(KEYPAD)
        listOf("0", "1", "7", "7").forEach { compose.onNodeWithText(it).performClick() }
        compose.onNodeWithText("Bruno").performClick()
        assertEquals("8155500177", dialed)
        compose.onNodeWithContentDescription("Erase").performClick()
        assertEquals("815550017", dialed)
        compose.onNodeWithContentDescription("Erase").performTouchInput { longClick() }
        assertEquals("", dialed)
        assertEquals(listOf("key 0", "key 1", "key 7", "key 7"), asked)
    }

    @Test
    fun `a number that is nobody's can be saved from the keypad`() {
        dialed = "99"
        show(KEYPAD)
        compose.onNodeWithText("Save contact").assertDoesNotExist()
        compose.onNodeWithText("9").performClick()
        compose.onNodeWithText("Save contact").performClick()
        dialed = "*#06#"
        compose.onNodeWithText("Save contact").assertDoesNotExist()
        assertEquals(listOf("key 9", "save 999"), asked)
    }

    @Test
    fun `a number that is nobody's opens from the recent calls, and becomes the person once saved`() {
        var known by mutableStateOf(SAMPLE)
        compose.setContent { BriseTheme { PhoneScreen(known, FakeAsks(asked), rememberPagerState(RECENT) { 3 }, "", {}, TODAY, ZONE) } }
        compose.onNodeWithText("81 5550 0109").performClick()
        compose.onNodeWithText("Save contact").performClick()
        assertEquals(listOf("save 8155500109"), asked)
        known = SAMPLE.copy(people = SAMPLE.people!! + Person(9, "Zeca", "Zeca", listOf("81 5550 0109"), false))
        compose.onNodeWithText("Zeca").assertIsDisplayed()
        compose.onNodeWithText("Save contact").assertDoesNotExist()
    }

    @Test
    fun `holding the 0 writes a plus, and holding the 1 calls the voicemail`() {
        show(KEYPAD)
        compose.onNodeWithText("0").performTouchInput { longClick() }
        assertEquals("+", dialed)
        compose.onNodeWithText("1").performTouchInput { longClick() }
        assertEquals(listOf("voicemail"), asked)
    }

    @Test
    fun `with nothing written, Call writes the last number called`() {
        show(KEYPAD)
        compose.onNodeWithText("Call").performClick()
        assertEquals("8155500142", dialed)
        assertEquals(emptyList<String>(), asked)
        compose.onNodeWithText("Call").performClick()
        assertEquals(listOf("call 8155500142"), asked)
    }

    @Test
    fun `a favorite is a tile and is in the list too`() {
        show(PEOPLE)
        compose.onAllNodesWithText("Bruno")[0].performClick()
        compose.onNodeWithText("Message").assertIsDisplayed()
    }

    @Test
    fun `without being the phone app it asks to be`() {
        show(RECENT, Known(isPhoneApp = false))
        compose.onNodeWithText("Use for calls").performClick()
        assertEquals(listOf("become"), asked)
    }

    @Test
    fun `during a call the controls do what they say`() {
        val model = CallModel().apply { exchange = FakeExchange(asked); put(Call(1, "8155500142", "Ana", Stage.Active, NOW.minusSeconds(65), canHold = true)); sound(muted = true, speaker = false) }
        compose.setContent { BriseTheme { CallScreen(model.calls.value, model, { NOW }) { asked += "add" } } }
        compose.onNodeWithText("1:05").assertIsDisplayed()
        compose.onNodeWithText("Mute").assertIsOn().performClick()
        compose.onNodeWithText("More").performClick()
        compose.onNodeWithText("Hold").performClick()
        compose.onNodeWithText("Add call").performClick()
        compose.onNodeWithText("Keypad").performClick()
        compose.onNodeWithText("5").performClick()
        compose.onNodeWithText("End call").performClick()
        assertEquals(listOf("mute false", "hold 1 true", "add", "tone 1 5", "end 1"), asked)
    }

    @Test
    fun `the keys close when the call in front is another`() {
        val model = CallModel().apply { exchange = FakeExchange(asked); put(Call(2, "2", "Bruno", Stage.Active)); put(Call(1, "1", "Ana", Stage.Held)) }
        var calls by mutableStateOf(model.calls.value)
        compose.setContent { BriseTheme { CallScreen(calls, model, { NOW }) {} } }
        compose.onNodeWithText("Keypad").performClick()
        compose.onNodeWithText("Hide keypad").assertIsDisplayed()
        calls = Calls(listOf(Call(1, "1", "Ana", Stage.Active)))
        compose.onNodeWithText("Mute").assertIsDisplayed()
    }

    @Test
    fun `a call that arrives is answered or declined`() {
        val model = CallModel().apply { exchange = FakeExchange(asked); put(Call(1, "", null, Stage.Incoming)) }
        compose.setContent { BriseTheme { CallScreen(model.calls.value, model) {} } }
        compose.onNodeWithText("Hidden number").assertIsDisplayed()
        compose.onNodeWithText("Answer").performClick()
        compose.onNodeWithText("Decline").performClick()
        assertEquals(listOf("answer 1", "decline 1"), asked)
    }

    @Test
    fun `with two SIM cards it asks which`() {
        val model = CallModel().apply { exchange = FakeExchange(asked); put(Call(1, "190", null, Stage.Choosing, lines = listOf(Line("a", "Work"), Line("b", "Home")))) }
        compose.setContent { BriseTheme { CallScreen(model.calls.value, model) {} } }
        compose.onNodeWithText("Home").performClick()
        assertEquals(listOf("choose 1 b"), asked)
    }
}
