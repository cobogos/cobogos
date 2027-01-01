package org.cobogos.clock

/**
 * The timer. Its times are in milliseconds of the clock that counts from when the phone started, which
 * nobody can set forward or back.
 *
 * It has an end while it runs, and [left] while it is paused.
 */
data class Countdown(val total: Long, val left: Long, val endsAt: Long? = null) {
    val running: Boolean get() = endsAt != null

    /** It ran to its end, and sounds until someone answers. */
    fun ended(now: Long): Boolean = running && left(now) == 0L

    fun left(now: Long): Long = if (endsAt == null) left else (endsAt - now).coerceIn(0, total)

    fun share(now: Long): Float = left(now) / total.toFloat()

    /**
     * How long until the timer looks different: its text changes each second, and the block that empties
     * moves through [steps] places. Null when nothing will change.
     */
    fun nextChange(now: Long, steps: Int): Long? {
        val left = left(now)
        if (!running || left == 0L) return null
        return minOf((left - 1) % 1000 + 1, (total / steps).coerceAtLeast(1))
    }

    fun paused(now: Long) = Countdown(total, left(now))

    fun resumed(now: Long) = copy(endsAt = now + left)

    companion object {
        fun start(length: Long, now: Long) = Countdown(length, length, now + length)
    }
}

/** The stopwatch. [since] is when it was last started, in the same clock as the timer, or null while it is stopped. */
data class Stopwatch(val passed: Long = 0, val since: Long? = null, val laps: List<Long> = emptyList()) {
    val running: Boolean get() = since != null

    fun passed(now: Long): Long = passed + if (since == null) 0 else now - since

    /** How long until the next tenth of a second, which is as fine as it is shown. Null while it is stopped. */
    fun nextChange(now: Long): Long? = if (running) 100 - passed(now) % 100 else null

    fun started(now: Long) = copy(since = now)

    fun stopped(now: Long) = copy(passed = passed(now), since = null)

    fun lap(now: Long) = copy(laps = laps + passed(now))

    /** The length of each lap, the newest first, with its number. */
    fun lapLengths(): List<Pair<Int, Long>> = laps.mapIndexed { index, at -> index + 1 to at - (laps.getOrNull(index - 1) ?: 0) }.reversed()
}

/** 4:05, or 1:04:05 from an hour on. A timer that has just started shows all of its length. */
fun spellTimer(left: Long): String {
    val seconds = (left + 999) / 1000
    val (hours, minutes) = seconds / 3600 to seconds / 60 % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds % 60) else "%d:%02d".format(minutes, seconds % 60)
}

/** 4:05.2, or 1:04:05.2 from an hour on. */
fun spellStopwatch(passed: Long): String {
    val seconds = passed / 1000
    val (hours, minutes) = seconds / 3600 to seconds / 60 % 60
    val tenth = passed / 100 % 10
    return if (hours > 0) "%d:%02d:%02d.%d".format(hours, minutes, seconds % 60, tenth) else "%d:%02d.%d".format(minutes, seconds % 60, tenth)
}
