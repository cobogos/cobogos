package org.cobogos.phone

import org.cobogos.phone.call.MissedCall
import org.cobogos.phone.call.MissedFrom
import org.cobogos.phone.call.byNumber
import org.junit.Assert.assertEquals
import org.junit.Test

class MissedTest {
    @Test fun `the calls of one number are said once, the newest first`() {
        val missed = listOf(MissedCall("1", "Ana", 10), MissedCall("2", null, 20), MissedCall("1", null, 30)).byNumber()
        assertEquals(listOf(MissedFrom("1", "Ana", 30, 2), MissedFrom("2", null, 20, 1)), missed)
    }

    @Test fun `hidden numbers are one, for they cannot be told apart`() {
        assertEquals(listOf(MissedFrom("", null, 20, 2)), listOf(MissedCall("", null, 10), MissedCall("", null, 20)).byNumber())
    }
}
