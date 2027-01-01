package org.cobogos.clock

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.widget.Toast
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.Calendar
import org.cobogos.clock.ring.RingService
import org.cobogos.clock.ui.ALARMS
import org.cobogos.clock.ui.TIMER
import org.cobogos.clock.ui.spell

/** What other apps may ask of the clock of the phone: the intents of android.provider.AlarmClock. It has no screen. */
class RequestActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        answer(intent)
        finish()
    }

    private fun answer(intent: Intent) {
        val quiet = intent.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false)
        when (intent.action) {
            AlarmClock.ACTION_SET_ALARM -> {
                val alarm = clock.state.value.alarmFrom(intent)
                if (alarm != null) {
                    clock.save(alarm)
                    Toast.makeText(this, getString(R.string.alarm_at, spell(alarm.hour, alarm.minute)), Toast.LENGTH_SHORT).show()
                }
                if (alarm == null || !quiet) open(ALARMS)
            }
            AlarmClock.ACTION_SET_TIMER -> {
                val seconds = intent.getIntExtra(AlarmClock.EXTRA_LENGTH, 0)
                if (seconds in 1..MOST_SECONDS) clock.startTimer(seconds * 1000L)
                if (seconds !in 1..MOST_SECONDS || !quiet) open(TIMER)
            }
            AlarmClock.ACTION_SHOW_ALARMS -> open(ALARMS)
            AlarmClock.ACTION_SHOW_TIMERS -> open(TIMER)
            AlarmClock.ACTION_DISMISS_TIMER -> if (RingService.sounding.value == Sounding.Timer) tell(Sounding.Timer, RingService.STOP) else clock.cancelTimer()
            // Which alarm is meant may not be clear, so only the one that sounds is answered without asking.
            AlarmClock.ACTION_DISMISS_ALARM -> (RingService.sounding.value as? Sounding.Alarm)?.let { tell(it, RingService.STOP) } ?: open(ALARMS)
            AlarmClock.ACTION_SNOOZE_ALARM -> (RingService.sounding.value as? Sounding.Alarm)?.let { tell(it, RingService.LATER) }
        }
    }

    private fun tell(what: Sounding, action: String) = startService(RingService.answer(this, what, action))

    private fun open(section: Int) = startActivity(ClockActivity.intent(this, section).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** A day, which is as long as Android lets another app ask for. */
private const val MOST_SECONDS = 24 * 60 * 60

/** The alarm an app asks for, or null when it says no valid hour. One that exists already is turned on, and not repeated. */
internal fun ClockState.alarmFrom(intent: Intent): Alarm? {
    val hour = intent.getIntExtra(AlarmClock.EXTRA_HOUR, -1)
    val minute = intent.getIntExtra(AlarmClock.EXTRA_MINUTES, 0)
    if (hour !in 0..23 || minute !in 0..59) return null
    val days = intent.getIntegerArrayListExtra(AlarmClock.EXTRA_DAYS).orEmpty().mapNotNull { day ->
        // Calendar counts from Sunday, and DayOfWeek from Monday.
        day.takeIf { it in Calendar.SUNDAY..Calendar.SATURDAY }?.let { DayOfWeek.of((it + 5) % 7 + 1) }
    }.toSet()
    val sound = intent.getStringExtra(AlarmClock.EXTRA_RINGTONE)?.let { if (it == AlarmClock.VALUE_RINGTONE_SILENT) "" else it }
    val label = intent.getStringExtra(AlarmClock.EXTRA_MESSAGE).orEmpty().take(LONGEST_LABEL)
    val same = alarms.find { LocalTime.of(it.hour, it.minute) == LocalTime.of(hour, minute) && it.days == days && it.label == label && it.sound == sound }
    return same?.copy(on = true) ?: Alarm(freeId(), hour, minute, days, sound = sound, label = label)
}

/** What another app writes is shown in one line. */
private const val LONGEST_LABEL = 60
