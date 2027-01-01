package org.cobogos.phone

import java.time.Instant

/** Where a call is. */
enum class Stage { Incoming, Choosing, Dialing, Active, Held, Over }

/** One of the SIM cards, or another way to call, when the user has to say which. */
data class Line(val id: String, val name: String)

/** A call under way. [since] is when the other side answered. [lines] are asked about while it is [Stage.Choosing]. */
data class Call(
    val id: Int,
    val number: String,
    val name: String? = null,
    val stage: Stage,
    val since: Instant? = null,
    val canHold: Boolean = false,
    val lines: List<Line> = emptyList(),
    /** Why it ended, in the words of Android, when there is something to say. */
    val why: String? = null,
)

/** Everything the screen of a call shows. */
data class Calls(val all: List<Call> = emptyList(), val muted: Boolean = false, val speaker: Boolean = false) {
    /** The call the screen is about: what has to be answered first, then what is being spoken. */
    val front: Call? = ORDER.firstNotNullOfOrNull { stage -> all.find { it.stage == stage } }

    /** The other one, when there are two. */
    val behind: Call? = all.find { it.id != front?.id && it.stage != Stage.Over }

    private companion object {
        val ORDER = listOf(Stage.Incoming, Stage.Choosing, Stage.Dialing, Stage.Active, Stage.Held, Stage.Over)
    }
}

/** What can be done to a call. Android does it, and the tests have their own. */
interface Exchange {
    fun answer(id: Int)
    fun decline(id: Int)
    fun hangUp(id: Int)
    fun hold(id: Int, on: Boolean)
    fun choose(id: Int, line: String)
    fun mute(on: Boolean)
    fun speaker(on: Boolean)
    fun tone(id: Int, key: Char)
}

/** How long a call has been going, as 0:07, 12:30, or 1:02:03. */
fun spellLength(seconds: Long): String {
    val rest = "%02d".format(seconds % 60)
    return if (seconds < 3600) "${seconds / 60}:$rest" else "${seconds / 3600}:${"%02d".format(seconds / 60 % 60)}:$rest"
}
