package org.cobogos.phone

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** How a call ended up. */
enum class Kind { Incoming, Outgoing, Missed, Declined }

/** One line of the recent calls: a call, or the same one several times in a row. [number] is empty when it was hidden. */
data class Recent(val ids: List<Long>, val number: String, val name: String?, val kind: Kind, val at: Instant)

/** The calls under the day they were made, newest first. The same call again in a row is one line. */
fun List<Recent>.byDay(zone: ZoneId): List<Pair<LocalDate, List<Recent>>> = sortedByDescending { it.at }
    .groupBy { it.at.atZone(zone).toLocalDate() }
    .map { (day, calls) ->
        day to calls.fold(mutableListOf<Recent>()) { lines, call ->
            val last = lines.lastOrNull()
            if (last != null && call.number.isNotEmpty() && last.number == call.number && last.kind == call.kind) {
                lines[lines.lastIndex] = last.copy(ids = last.ids + call.ids)
            } else {
                lines += call
            }
            lines
        }
    }
