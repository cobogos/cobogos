package org.cobogos.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallModelTest {
    private val asked = mutableListOf<String>()
    private val model = CallModel().apply { exchange = FakeExchange(asked) }

    @Test
    fun `a call that arrives during another is the one in front`() {
        model.put(Call(1, "1", stage = Stage.Active))
        model.put(Call(2, "2", stage = Stage.Incoming))
        assertEquals(2, model.calls.value.front?.id)
        assertEquals(1, model.calls.value.behind?.id)
        model.answer()
        assertEquals(listOf("answer 2"), asked)
    }

    @Test
    fun `what is done goes to the call in front`() {
        model.put(Call(1, "1", stage = Stage.Held, canHold = true))
        model.put(Call(2, "2", stage = Stage.Active, canHold = true))
        model.hold(); model.tone('5'); model.swap(); model.hangUp()
        assertEquals(listOf("hold 2 true", "tone 2 5", "hold 1 false", "end 2"), asked)
    }

    @Test
    fun `a call that cannot be held is not`() {
        model.put(Call(1, "1", stage = Stage.Active))
        model.hold()
        assertEquals(emptyList<String>(), asked)
    }

    @Test
    fun `a call changes in its place, and the last one leaves nothing behind`() {
        model.put(Call(1, "1", stage = Stage.Dialing))
        model.put(Call(1, "1", stage = Stage.Active))
        assertEquals(1, model.calls.value.all.size)
        model.sound(muted = true, speaker = true)
        model.remove(1)
        assertEquals(Calls(), model.calls.value)
        assertNull(model.calls.value.front)
    }

    @Test
    fun `when one of two ends, the one that waited is spoken with again`() {
        model.put(Call(1, "1", stage = Stage.Held, since = NOW, canHold = true))
        model.put(Call(2, "2", stage = Stage.Active, since = NOW))
        model.remove(2)
        model.remove(2)
        assertEquals(listOf("hold 1 false"), asked)
    }

    @Test
    fun `a call on hold stays so when another that was never answered goes away`() {
        model.put(Call(1, "1", stage = Stage.Held, since = NOW, canHold = true))
        model.put(Call(2, "2", stage = Stage.Incoming))
        model.remove(2)
        assertEquals(emptyList<String>(), asked)
    }

    @Test
    fun `mute and speaker ask for the opposite of what is`() {
        model.put(Call(1, "1", stage = Stage.Active))
        model.mute(); model.sound(muted = true, speaker = false); model.mute(); model.speaker()
        assertEquals(listOf("mute true", "mute false", "speaker true"), asked)
    }

    @Test
    fun `the length of a call is written as on a clock`() {
        assertEquals(listOf("0:07", "12:30", "1:02:03"), listOf(7L, 750L, 3723L).map(::spellLength))
    }
}

class FakeExchange(private val asked: MutableList<String> = mutableListOf()) : Exchange {
    override fun answer(id: Int) { asked += "answer $id" }
    override fun decline(id: Int) { asked += "decline $id" }
    override fun hangUp(id: Int) { asked += "end $id" }
    override fun hold(id: Int, on: Boolean) { asked += "hold $id $on" }
    override fun choose(id: Int, line: String) { asked += "choose $id $line" }
    override fun mute(on: Boolean) { asked += "mute $on" }
    override fun speaker(on: Boolean) { asked += "speaker $on" }
    override fun tone(id: Int, key: Char) { asked += "tone $id $key" }
}
