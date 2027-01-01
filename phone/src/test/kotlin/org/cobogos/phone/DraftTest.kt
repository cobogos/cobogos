package org.cobogos.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DraftTest {
    @Test
    fun `a number emptied is removed, one rewritten is changed, and those after the last are new`() {
        assertEquals(
            Changes(listOf("1111"), listOf("2222" to "2223"), listOf("4444")),
            changes(listOf("1111", "2222", "3333"), listOf(" ", "2223 ", "3333", "4444", "")),
        )
    }

    @Test
    fun `nothing changes when nothing was written`() = assertEquals(Changes(), changes(listOf("1111"), listOf("1111", "")))

    @Test
    fun `only someone with a name and a number can be kept`() {
        assertTrue(Draft("Ana", listOf("1")).canBeKept)
        assertFalse(Draft(" ", listOf("1")).canBeKept)
        assertFalse(Draft("Ana", listOf("")).canBeKept)
    }

    @Test
    fun `the same number from two accounts is one`() {
        assertTrue(sameNumber("81 5550-0142", "8155500142"))
        assertFalse(sameNumber("81 5550 0142", "81 5550 0143"))
    }
}
