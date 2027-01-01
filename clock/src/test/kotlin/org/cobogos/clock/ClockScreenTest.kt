package org.cobogos.clock

import android.content.Intent
import android.provider.AlarmClock
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.DayOfWeek
import java.util.Calendar
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.MotionLevel
import org.cobogos.clock.ui.ALARMS
import org.cobogos.clock.ui.ClockScreen
import org.cobogos.clock.ui.STOPWATCH
import org.cobogos.clock.ui.TIMER
import org.cobogos.clock.ui.WORLD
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
class ClockScreenTest {
    @get:Rule val rule = createComposeRule()

    private val time = FakeTime()
    private val model = ClockModel(MemoryStorage(), FakeWakeups(), time)
    private val state get() = model.state.value

    private fun open(page: Int) = rule.setContent {
        BriseTheme(BrisePreferences(motion = MotionLevel.Reduced)) { ClockScreen(model, time, rememberPagerState(page) { 4 }) }
    }

    @Test fun `a new alarm is saved on`() {
        open(ALARMS)
        rule.onNodeWithText("New alarm").performClick()
        rule.onNodeWithText("Save").performClick()
        assertEquals(listOf(true), state.alarms.map { it.on })
    }

    @Test fun `an alarm is opened and deleted`() {
        model.save(Alarm(1, 6, 30, label = "Padaria"))
        open(ALARMS)
        rule.onNodeWithText("Padaria · Once").performClick()
        rule.onNodeWithText("Delete").performClick()
        assertTrue(state.alarms.isEmpty())
    }

    @Test fun `a snoozed alarm says until when`() {
        model.save(Alarm(1, 6, 30))
        model.later(Sounding.Alarm(1))
        open(ALARMS)
        rule.onNodeWithText("Snoozed until", substring = true).assertIsDisplayed()
    }

    @Test fun `a city is found without its accents, added, and removed`() {
        open(WORLD)
        rule.onNodeWithText("Add city").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("bogota")
        rule.onNodeWithText("Bogot", substring = true, useUnmergedTree = false).performClick()
        assertEquals(listOf("America/Bogota"), state.cities)
        rule.onNodeWithText("Bogot", substring = true).performClick()
        rule.onNodeWithText("Remove").performClick()
        assertTrue(state.cities.isEmpty())
    }

    @Test fun `one tap starts a timer`() {
        open(TIMER)
        rule.onNodeWithContentDescription("Start 5 minutes").performClick()
        assertEquals(300_000L, state.timer?.total)
    }

    @Test fun `a timer that ended is answered on its page`() {
        model.startTimer(1_000)
        time.pass(1_000)
        open(TIMER)
        rule.onNodeWithText("Pause").assertDoesNotExist()
        rule.onNodeWithText("1 more minute").performClick()
        assertEquals(60_000L, state.timer?.total)
        time.pass(60_000)
        rule.mainClock.advanceTimeBy(60_000)
        rule.onNodeWithText("Stop").performClick()
        assertNull(state.timer)
    }

    @Test fun `out of sight nothing is counted, and back in sight the time is right`() {
        var reads = 0
        val counted = object : Time by time { override fun sinceStart(): Long { reads++; return time.since } }
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        }
        model.startStopwatch()
        rule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) { BriseTheme(BrisePreferences(motion = MotionLevel.Reduced)) { ClockScreen(model, counted, rememberPagerState(STOPWATCH) { 4 }) } }
        }
        rule.mainClock.advanceTimeBy(1_000)
        assertTrue("about ten times a second, and not at each frame: $reads", reads in 5..15)
        rule.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.CREATED }
        reads = 0
        time.pass(5_000)
        rule.mainClock.advanceTimeBy(5_000)
        assertEquals(0, reads)
        rule.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        rule.onNodeWithText("0:05.0").assertIsDisplayed()
    }

    @Test fun `another app sets an alarm by the intent of Android`() {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, 7).putExtra(AlarmClock.EXTRA_MINUTES, 15)
            .putExtra(AlarmClock.EXTRA_DAYS, arrayListOf(Calendar.SUNDAY, Calendar.MONDAY)).putExtra(AlarmClock.EXTRA_RINGTONE, AlarmClock.VALUE_RINGTONE_SILENT)
        val alarm = state.alarmFrom(intent)!!
        assertEquals(setOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY), alarm.days)
        assertEquals("", alarm.sound)
        model.save(alarm)
        model.turn(alarm.id, false)
        assertEquals("the same alarm is turned on, and not repeated", alarm.copy(on = true), state.alarmFrom(intent))
        assertNull(state.alarmFrom(Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, 24)))
        assertNull(state.alarmFrom(Intent(AlarmClock.ACTION_SET_ALARM)))
    }
}
