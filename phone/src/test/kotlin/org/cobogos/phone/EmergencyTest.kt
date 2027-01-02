package org.cobogos.phone

import org.junit.Assert.assertEquals
import org.junit.Test

class EmergencyTest {
    @Test
    fun `offers one number for each kind of help`() {
        val known = listOf(EmergencyNumber("112", emptySet()), EmergencyNumber("190", setOf(Help.Police)), EmergencyNumber("193", setOf(Help.Fire)), EmergencyNumber("192", setOf(Help.Ambulance)), EmergencyNumber("191", setOf(Help.Police)))
        assertEquals(listOf("190", "192", "193"), known.offered().map { it.number })
    }

    @Test
    fun `a number that calls everyone is there once`() =
        assertEquals(listOf(EmergencyNumber("911", Help.entries.toSet())), listOf(EmergencyNumber("911", Help.entries.toSet())).offered())

    @Test
    fun `where no number says who comes, the first is offered for everything`() =
        assertEquals(listOf(EmergencyNumber("112", emptySet())), listOf(EmergencyNumber("112", emptySet()), EmergencyNumber("911", emptySet())).offered())
}
