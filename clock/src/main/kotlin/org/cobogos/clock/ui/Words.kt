package org.cobogos.clock.ui

import android.content.Context
import android.icu.text.MeasureFormat
import android.icu.text.TimeZoneNames
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.icu.util.TimeZone
import android.text.format.DateFormat
import java.text.Collator
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.abs
import org.cobogos.clock.R
import org.cobogos.clock.WEEKEND
import org.cobogos.clock.WORK_DAYS

internal val Context.locale: Locale get() = resources.configuration.locales[0]

/** A time of the day as the user has it, and the half of the day apart from it, which the 24-hour clock has not. */
internal fun Context.timeOfDay(hour: Int, minute: Int): Pair<String, String?> {
    val time = LocalTime.of(hour, minute)
    if (DateFormat.is24HourFormat(this)) return time.format(DateTimeFormatter.ofPattern("HH:mm", locale)) to null
    return time.format(DateTimeFormatter.ofPattern("h:mm", locale)) to halfOfDay(hour >= 12)
}

internal fun Context.halfOfDay(afternoon: Boolean): String = LocalTime.of(if (afternoon) 12 else 0, 0).format(DateTimeFormatter.ofPattern("a", locale))

fun Context.spell(hour: Int, minute: Int): String = timeOfDay(hour, minute).let { (time, half) -> if (half == null) time else "$time $half" }

/** The days of the week, from the one it starts on where the user is. */
internal fun Context.week(): List<DayOfWeek> = List(7) { WeekFields.of(locale).firstDayOfWeek.plus(it.toLong()) }

internal fun Context.letter(day: DayOfWeek): String = day.getDisplayName(TextStyle.NARROW_STANDALONE, locale)
internal fun Context.name(day: DayOfWeek): String = day.getDisplayName(TextStyle.FULL_STANDALONE, locale)

internal fun Context.spell(days: Set<DayOfWeek>): String = when {
    days.isEmpty() -> getString(R.string.once)
    days.size == 7 -> getString(R.string.every_day)
    days == WORK_DAYS -> getString(R.string.weekdays)
    days == WEEKEND -> getString(R.string.weekends)
    else -> week().filter { it in days }.joinToString { it.getDisplayName(TextStyle.SHORT_STANDALONE, locale) }
}

/** A city by its time zone, named in the user's language. */
internal data class City(val zone: String, val name: String)

internal fun Context.city(zone: String): City =
    City(zone, TimeZoneNames.getInstance(locale).getExemplarLocationName(zone) ?: zone.substringAfterLast('/').replace('_', ' '))

/** Every city the phone knows the time of, by name. */
internal fun Context.everyCity(): List<City> {
    val names = Collator.getInstance(locale)
    return TimeZone.getAvailableIDs(TimeZone.SystemTimeZoneType.CANONICAL_LOCATION, null, null).map(::city).sortedWith { one, other -> names.compare(one.name, other.name) }
}

/** How far a city is from here: "3 hours ahead, tomorrow". */
internal fun Context.distance(zone: String, now: Instant, here: ZoneId): String {
    val there = ZoneId.of(zone)
    val minutes = (there.rules.getOffset(now).totalSeconds - here.rules.getOffset(now).totalSeconds) / 60
    val days = ChronoUnit.DAYS.between(now.atZone(here).toLocalDate(), now.atZone(there).toLocalDate())
    val parts = listOfNotNull(
        Measure(abs(minutes) / 60, MeasureUnit.HOUR).takeIf { abs(minutes) >= 60 },
        Measure(abs(minutes) % 60, MeasureUnit.MINUTE).takeIf { minutes % 60 != 0 },
    )
    val far = when {
        minutes == 0 -> getString(R.string.same_time)
        else -> getString(if (minutes > 0) R.string.ahead else R.string.behind, MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE).formatMeasures(*parts.toTypedArray()))
    }
    return when (days) {
        1L -> getString(R.string.with_day, far, getString(R.string.tomorrow))
        -1L -> getString(R.string.with_day, far, getString(R.string.yesterday))
        else -> far
    }
}
