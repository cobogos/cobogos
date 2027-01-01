package org.cobogos.clock

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** The one thing worth saying about the state from outside the app. A timer comes before an alarm. */
sealed interface Glance {
    data class Running(val endsAt: Instant) : Glance
    data class Paused(val left: Long) : Glance
    data class Next(val at: ZonedDateTime) : Glance
    data object Nothing : Glance
}

/** [now] and [sinceStart] are the same moment on the two clocks of [Time]. */
fun ClockState.glance(now: Instant, sinceStart: Long, zone: ZoneId): Glance {
    val timer = timer
    return when {
        timer != null && timer.running -> Glance.Running(now.plusMillis(timer.left(sinceStart)))
        timer != null -> Glance.Paused(timer.left)
        else -> alarms.first(now, zone)?.let { (_, at) -> Glance.Next(at.atZone(zone)) } ?: Glance.Nothing
    }
}
