package org.cobogos.phone

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The calls of the phone as they are now. Android tells it, and the screens and the notification follow it. */
class CallModel {
    private val current = MutableStateFlow(Calls())
    val calls: StateFlow<Calls> = current

    /** There while Android has a call for this app. */
    var exchange: Exchange? = null

    fun put(call: Call) {
        val all = current.value.all
        current.value = current.value.copy(all = if (all.any { it.id == call.id }) all.map { if (it.id == call.id) call else it } else all + call)
    }

    /** Whether the screen of the call is in sight. It shows a call that arrives by itself, without a band over it. */
    var inSight = false

    /**
     * The last one leaves nothing behind: the next call starts with the microphone on and the speaker off.
     * When one of two ends, the one that waited is spoken with again, so that nobody is forgotten on hold.
     */
    fun remove(id: Int) {
        val before = current.value
        val rest = before.all.filter { it.id != id }
        if (rest.size == before.all.size) return
        current.value = if (rest.isEmpty()) Calls() else before.copy(all = rest)
        val ended = before.all.first { it.id == id }
        rest.singleOrNull()?.takeIf { it.stage == Stage.Held && ended.since != null }?.let { exchange?.hold(it.id, false) }
    }

    fun sound(muted: Boolean, speaker: Boolean) { current.value = current.value.copy(muted = muted, speaker = speaker) }

    fun answer() = front { exchange?.answer(it.id) }
    fun decline() = front { exchange?.decline(it.id) }
    fun hangUp() = front { exchange?.hangUp(it.id) }
    fun choose(line: Line) = front { exchange?.choose(it.id, line.id) }
    fun tone(key: Char) = front { exchange?.tone(it.id, key) }
    fun hold() = front { if (it.canHold) exchange?.hold(it.id, it.stage != Stage.Held) }
    fun mute() { exchange?.mute(!calls.value.muted) }
    fun speaker() { exchange?.speaker(!calls.value.speaker) }

    /** Speaks with the other one, and Android puts this one on hold. */
    fun swap() { calls.value.behind?.let { exchange?.hold(it.id, false) } }

    private fun front(act: (Call) -> Unit) { calls.value.front?.let(act) }
}
