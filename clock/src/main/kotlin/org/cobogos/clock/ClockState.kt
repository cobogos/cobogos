package org.cobogos.clock

import java.time.DayOfWeek
import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject

/** All that Clock keeps. */
data class ClockState(
    val alarms: List<Alarm> = emptyList(),
    /** Time zones, by the name of each in the tz database, after the one of the phone. */
    val cities: List<String> = emptyList(),
    val timer: Countdown? = null,
    val stopwatch: Stopwatch = Stopwatch(),
) {
    fun alarm(id: Int): Alarm? = alarms.find { it.id == id }

    /** Puts an alarm in place of the one with its number, or adds it. They are kept by time of the day. */
    fun with(alarm: Alarm) = copy(alarms = (alarms.filter { it.id != alarm.id } + alarm).sortedWith(compareBy({ it.hour }, { it.minute }, { it.id })))

    fun without(id: Int) = copy(alarms = alarms.filter { it.id != id })

    /** A number no alarm has. */
    fun freeId(): Int = (alarms.maxOfOrNull { it.id } ?: 0) + 1
}

/**
 * The state as text. [started] is when the phone started, by the clock on the wall: the times of the timer
 * and the stopwatch count from there, and are kept as times on the wall so that they survive a restart.
 */
internal fun ClockState.toJson(started: Long): String = JSONObject()
    .put("alarms", JSONArray(alarms.map { alarm ->
        JSONObject()
            .put("id", alarm.id).put("hour", alarm.hour).put("minute", alarm.minute).put("on", alarm.on).put("label", alarm.label)
            .put("days", JSONArray(alarm.days.sorted().map { it.value }))
            .putOpt("sound", alarm.sound)
            .putOpt("snoozedUntil", alarm.snoozedUntil?.toEpochMilli())
    }))
    .put("cities", JSONArray(cities))
    .putOpt("timer", timer?.let { JSONObject().put("total", it.total).put("left", it.left).putOpt("endsAt", it.endsAt?.plus(started)) })
    .put("stopwatch", JSONObject().put("passed", stopwatch.passed).putOpt("since", stopwatch.since?.plus(started)).put("laps", JSONArray(stopwatch.laps)))
    .toString()

internal fun clockState(json: String, started: Long): ClockState = JSONObject(json).run {
    ClockState(
        alarms = getJSONArray("alarms").objects().map {
            Alarm(
                it.getInt("id"), it.getInt("hour"), it.getInt("minute"),
                it.getJSONArray("days").let { days -> List(days.length()) { index -> DayOfWeek.of(days.getInt(index)) }.toSet() },
                it.getBoolean("on"), it.optString("sound").takeIf { _ -> it.has("sound") }, it.optString("label"),
                it.optLong("snoozedUntil").takeIf { _ -> it.has("snoozedUntil") }?.let(Instant::ofEpochMilli),
            )
        },
        cities = getJSONArray("cities").let { all -> List(all.length(), all::getString) },
        timer = optJSONObject("timer")?.let { Countdown(it.getLong("total"), it.getLong("left"), it.time("endsAt", started)) },
        stopwatch = getJSONObject("stopwatch").let {
            val laps = it.getJSONArray("laps")
            Stopwatch(it.getLong("passed"), it.time("since", started), List(laps.length(), laps::getLong))
        },
    )
}

private fun JSONObject.time(name: String, started: Long): Long? = if (has(name)) getLong(name) - started else null

private fun JSONArray.objects(): List<JSONObject> = List(length(), ::getJSONObject)
