package org.cobogos.clock

import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The two clocks of a phone. [now] is the one on the wall; [sinceStart] only goes forward. */
interface Time {
    fun now(): Instant
    fun sinceStart(): Long
    fun zone(): ZoneId
}

/** Asks the phone to wake this app up. Null means that there is nothing to wake up for. */
interface Wakeups {
    fun alarmAt(alarm: Alarm?, at: Instant?)
    fun timerAt(sinceStart: Long?)
}

/** What is kept between one run and the next. */
interface Storage {
    fun read(): String?
    fun write(text: String)
}

/** What can sound, and take over the phone. */
sealed interface Sounding {
    data class Alarm(val id: Int) : Sounding
    data object Timer : Sounding
}

/** The only place where the state changes. Each change is kept, and sets the next time the phone wakes up. */
class ClockModel(
    private val storage: Storage,
    private val wakeups: Wakeups,
    private val time: Time,
    private val show: (Glance) -> Unit = {},
) {
    private val current = MutableStateFlow(read())
    val state: StateFlow<ClockState> = current

    /** The end of the timer that has already sounded: the phone is not woken up for it again. */
    private var rang: Long? = null

    private fun started() = time.now().toEpochMilli() - time.sinceStart()

    private fun read(): ClockState = storage.read()?.let { text -> runCatching { clockState(text, started()) }.getOrNull() } ?: ClockState()

    @Synchronized
    fun change(change: (ClockState) -> ClockState) {
        val new = change(current.value)
        if (new == current.value) return
        current.value = new
        storage.write(new.toJson(started()))
        schedule()
    }

    /** Also called when the phone starts, and when its time or place changes. */
    fun schedule() {
        val next = state.value.alarms.first(time.now(), time.zone())
        wakeups.alarmAt(next?.first, next?.second)
        wakeups.timerAt(state.value.timer?.endsAt?.takeIf { it != rang })
        show(state.value.glance(time.now(), time.sinceStart(), time.zone()))
    }

    /**
     * Something is due while [sounding] may still be: says which of the two sounds now, and puts the other
     * off, so that neither is lost. A timer never takes the place of an alarm.
     */
    @Synchronized
    fun due(what: Sounding, sounding: Sounding?): Sounding {
        if (what == Sounding.Timer) rang = state.value.timer?.endsAt
        val one = if (what == Sounding.Timer && sounding != null) sounding else what
        val other = if (one == what) sounding else what
        if (other != null && other != one) later(other)
        // The next alarm of the list is the one the phone has to wake up for now.
        schedule()
        return one
    }

    /** Whether there is still a reason for it to sound: it was not turned off, deleted, or started again. */
    fun sounds(what: Sounding): Boolean = when (what) {
        is Sounding.Alarm -> state.value.alarm(what.id)?.on == true
        Sounding.Timer -> state.value.timer?.ended(time.sinceStart()) == true
    }

    fun save(alarm: Alarm) = change { it.with(alarm) }
    fun delete(id: Int) = change { it.without(id) }
    fun turn(id: Int, on: Boolean) = change { state -> state.alarm(id)?.let { state.with(it.copy(on = on, snoozedUntil = null)) } ?: state }

    fun startTimer(length: Long) = change { it.copy(timer = Countdown.start(length, time.sinceStart())) }
    fun holdTimer() = change { state -> state.copy(timer = state.timer?.let { if (it.running) it.paused(time.sinceStart()) else it.resumed(time.sinceStart()) }) }
    fun cancelTimer() = change { it.copy(timer = null) }

    fun startStopwatch() = change { it.copy(stopwatch = it.stopwatch.started(time.sinceStart())) }
    fun stopStopwatch() = change { it.copy(stopwatch = it.stopwatch.stopped(time.sinceStart())) }
    fun lap() = change { it.copy(stopwatch = it.stopwatch.lap(time.sinceStart())) }
    fun resetStopwatch() = change { it.copy(stopwatch = Stopwatch()) }

    fun addCity(zone: String) = change { if (zone in it.cities) it else it.copy(cities = it.cities + zone) }
    fun removeCity(zone: String) = change { it.copy(cities = it.cities - zone) }

    fun stop(what: Sounding) = when (what) {
        is Sounding.Alarm -> change { state -> state.sounding(what.id).fold(state) { all, alarm -> all.with(alarm.stopped()) } }
        Sounding.Timer -> cancelTimer()
    }

    /** Snooze for an alarm, and one more minute for a timer. */
    fun later(what: Sounding) = when (what) {
        is Sounding.Alarm -> change { state ->
            val (first, others) = state.sounding(what.id).partition { it.id == what.id }
            // Of several at the same time, one comes back.
            others.fold(first.fold(state) { all, alarm -> all.with(alarm.snoozed(time.now())) }) { all, alarm -> all.with(alarm.stopped()) }
        }
        Sounding.Timer -> startTimer(60_000)
    }

    /** The alarm with this number, and the others of the same time: they sound as one. */
    private fun ClockState.sounding(id: Int): List<Alarm> {
        val first = alarm(id) ?: return emptyList()
        return listOf(first) + alarms.filter { it.id != id && it.on && it.days.isEmpty() && it.hour == first.hour && it.minute == first.minute }
    }
}
