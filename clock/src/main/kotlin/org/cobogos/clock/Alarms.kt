package org.cobogos.clock

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** How long a snoozed alarm is quiet, and how long one sounds with nobody there. */
const val SNOOZE_MINUTES = 10L
const val SOUNDS_FOR_MINUTES = 10L

/**
 * An alarm. Without [days] it sounds once and turns itself off.
 *
 * [sound] is the address of a sound, null for the one the phone uses for alarms, and empty for none.
 */
data class Alarm(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val days: Set<DayOfWeek> = emptySet(),
    val on: Boolean = true,
    val sound: String? = null,
    val label: String = "",
    /** When it sounds again, after Snooze. */
    val snoozedUntil: Instant? = null,
) {
    /** The next time it sounds after [now], or null when it is off. */
    fun next(now: Instant, zone: ZoneId): Instant? {
        if (!on) return null
        if (snoozedUntil != null && snoozedUntil > now) return snoozedUntil
        val today = now.atZone(zone).toLocalDate()
        // A week and a day: the same day of the next week counts when today's time has passed.
        return (0L..7L).asSequence()
            .map { today.plusDays(it) }
            .filter { days.isEmpty() || it.dayOfWeek in days }
            // An hour that the clocks skip sounds as soon as they have skipped it.
            .map { it.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant() }
            .firstOrNull { it > now }
    }

    /** What is left of it after it was stopped. */
    fun stopped() = copy(on = on && days.isNotEmpty(), snoozedUntil = null)

    fun snoozed(now: Instant) = copy(snoozedUntil = now.plusSeconds(SNOOZE_MINUTES * 60))
}

/** The alarm that sounds first, and when. */
fun List<Alarm>.first(now: Instant, zone: ZoneId): Pair<Alarm, Instant>? =
    mapNotNull { alarm -> alarm.next(now, zone)?.let { alarm to it } }.minByOrNull { it.second }

val WORK_DAYS: Set<DayOfWeek> = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
val WEEKEND: Set<DayOfWeek> = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
