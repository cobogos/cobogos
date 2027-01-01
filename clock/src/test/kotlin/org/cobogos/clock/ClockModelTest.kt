package org.cobogos.clock

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class FakeTime(var wall: Long = 1_800_000_000_000, var since: Long = 50_000) : Time {
    override fun now(): Instant = Instant.ofEpochMilli(wall)
    override fun sinceStart() = since
    override fun zone(): ZoneId = ZoneId.of("UTC")
    fun pass(milliseconds: Long) { wall += milliseconds; since += milliseconds }
}

class FakeWakeups : Wakeups {
    var alarm: Pair<Alarm?, Instant?> = null to null
    var timer: Long? = null
    override fun alarmAt(alarm: Alarm?, at: Instant?) { this.alarm = alarm to at }
    override fun timerAt(sinceStart: Long?) { timer = sinceStart }
}

class MemoryStorage(var text: String? = null) : Storage {
    override fun read() = text
    override fun write(text: String) { this.text = text }
}

// The text is written with the JSON of Android.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClockModelTest {
    private val time = FakeTime()
    private val wakeups = FakeWakeups()
    private val storage = MemoryStorage()
    private val model = ClockModel(storage, wakeups, time)
    private val state get() = model.state.value

    @Test fun `everything comes back after the app is closed`() {
        model.save(Alarm(3, 6, 30, WORK_DAYS, sound = "content://sound/1", label = "Padaria"))
        model.save(Alarm(4, 5, 0, sound = ""))
        model.later(Sounding.Alarm(3))
        model.addCity("Asia/Tokyo")
        model.startTimer(300_000)
        model.startStopwatch()
        model.lap()
        assertEquals(state, ClockModel(storage, FakeWakeups(), time).state.value)
    }

    @Test fun `a timer goes on across a restart of the phone`() {
        model.startTimer(300_000)
        time.pass(60_000)
        time.since = 5_000
        assertEquals(240_000, ClockModel(storage, FakeWakeups(), time).state.value.timer!!.left(time.since))
    }

    @Test fun `text that cannot be read starts over`() = assertEquals(ClockState(), ClockModel(MemoryStorage("{"), wakeups, time).state.value)

    @Test fun `each change sets when the phone wakes up`() {
        model.save(Alarm(1, 9, 0))
        assertEquals(1, wakeups.alarm.first?.id)
        model.turn(1, false)
        assertNull(wakeups.alarm.first)
        model.startTimer(1_000)
        assertEquals(time.since + 1_000, wakeups.timer)
        model.holdTimer()
        assertNull(wakeups.timer)
    }

    @Test fun `a paused timer keeps what is left, however long it waits`() {
        model.startTimer(300_000)
        time.pass(100_000)
        model.holdTimer()
        time.pass(900_000)
        assertEquals(200_000, state.timer!!.left(time.since))
        model.holdTimer()
        time.pass(50_000)
        assertEquals(150_000, state.timer!!.left(time.since))
    }

    @Test fun `stopping and putting off what sounds`() {
        model.save(Alarm(1, 9, 0))
        model.stop(Sounding.Alarm(1))
        assertFalse(state.alarm(1)!!.on)
        model.startTimer(5)
        model.later(Sounding.Timer)
        assertEquals(60_000, state.timer!!.left(time.since))
        model.stop(Sounding.Timer)
        assertNull(state.timer)
        // One that was deleted while it sounded.
        model.stop(Sounding.Alarm(99))
        model.later(Sounding.Alarm(99))
    }

    @Test fun `alarms are kept by time of the day`() {
        listOf(Alarm(1, 9, 0), Alarm(2, 6, 30), Alarm(3, 6, 5)).forEach(model::save)
        assertEquals(listOf(3, 2, 1), state.alarms.map { it.id })
        assertEquals(4, state.freeId())
    }

    @Test fun `laps are told one by one, the newest first`() {
        model.startStopwatch()
        time.pass(1_500)
        model.lap()
        time.pass(700)
        model.lap()
        assertEquals(listOf(2 to 700L, 1 to 1_500L), state.stopwatch.lapLengths())
        model.stopStopwatch()
        time.pass(10_000)
        assertEquals(2_200, state.stopwatch.passed(time.since))
    }

    @Test fun `times are spelled without jumping ahead`() {
        assertEquals("5:00", spellTimer(300_000))
        assertEquals("0:01", spellTimer(1))
        assertEquals("1:00:00", spellTimer(3_600_000))
        assertEquals("0:59.9", spellStopwatch(59_999))
        assertEquals("1:01:01.0", spellStopwatch(3_661_000))
    }

    @Test fun `a timer that has sounded does not wake the phone up again`() {
        model.startTimer(1_000)
        time.pass(1_000)
        assertEquals(Sounding.Timer, model.due(Sounding.Timer, null))
        assertNull(wakeups.timer)
        model.startStopwatch()
        assertNull("nor after another change", wakeups.timer)
        model.later(Sounding.Timer)
        assertEquals("one more minute is a new time", time.since + 60_000, wakeups.timer)
    }

    @Test fun `a timer waits for the alarm that is sounding, and an alarm does not wait`() {
        model.save(Alarm(1, 9, 0))
        model.startTimer(1_000)
        time.pass(1_000)
        assertEquals(Sounding.Alarm(1), model.due(Sounding.Timer, Sounding.Alarm(1)))
        assertNull("the alarm is not put off", state.alarm(1)!!.snoozedUntil)
        assertEquals(time.since + 60_000, wakeups.timer)
        time.pass(60_000)
        assertEquals(Sounding.Alarm(1), model.due(Sounding.Alarm(1), Sounding.Timer))
        assertEquals(time.since + 60_000, wakeups.timer)
    }

    @Test fun `what was answered in the app no longer sounds`() {
        model.startTimer(1_000)
        assertFalse(model.sounds(Sounding.Timer))
        time.pass(1_000)
        assertTrue(model.sounds(Sounding.Timer))
        model.cancelTimer()
        assertFalse(model.sounds(Sounding.Timer))
        model.save(Alarm(1, 9, 0))
        assertTrue(model.sounds(Sounding.Alarm(1)))
        model.turn(1, false)
        assertFalse(model.sounds(Sounding.Alarm(1)))
    }

    @Test fun `the timer and the stopwatch change no more often than what is shown`() {
        val timer = Countdown.start(300_000, 0)
        assertEquals("a step of the block", 300L, timer.nextChange(0, 1_000))
        assertEquals("the second comes first", 50L, timer.nextChange(950, 1_000))
        assertEquals("with few steps, once a second", 1_000L, timer.nextChange(1_000, 10))
        assertNull(timer.nextChange(300_000, 1_000))
        assertNull(timer.paused(500).nextChange(700, 1_000))
        val watch = Stopwatch().started(0)
        assertEquals(70L, watch.nextChange(1_230))
        assertNull(watch.stopped(1_230).nextChange(1_240))
    }
}
