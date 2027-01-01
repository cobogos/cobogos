package org.cobogos.phone

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecentTest {
    private val zone = ZoneId.of("America/Recife")
    private fun at(day: Int, hour: Int) = LocalDateTime.of(2027, 1, day, hour, 0).atZone(zone).toInstant()
    private fun call(id: Long, number: String, kind: Kind, day: Int, hour: Int) = Recent(listOf(id), number, null, kind, at(day, hour))

    @Test
    fun `calls are under the day they were made, newest first`() {
        val days = listOf(call(1, "1", Kind.Incoming, 3, 9), call(2, "2", Kind.Outgoing, 4, 8), call(3, "3", Kind.Missed, 4, 20)).byDay(zone)
        assertEquals(listOf(4, 3), days.map { it.first.dayOfMonth })
        assertEquals(listOf("3", "2"), days[0].second.map { it.number })
    }

    @Test
    fun `the same call again is one line with a count`() {
        val day = listOf(call(1, "1", Kind.Missed, 4, 8), call(2, "1", Kind.Missed, 4, 9), call(3, "2", Kind.Missed, 4, 10), call(4, "1", Kind.Missed, 4, 11)).byDay(zone).single().second
        assertEquals(listOf(listOf(4L), listOf(3L), listOf(2L, 1L)), day.map { it.ids })
        assertEquals("the time is the one of the last", at(4, 9), day[2].at)
    }

    @Test
    fun `a missed call and an answered one stay apart, and so do two days`() {
        val calls = listOf(call(1, "1", Kind.Missed, 3, 23), call(2, "1", Kind.Missed, 4, 1), call(3, "1", Kind.Incoming, 4, 2)).byDay(zone)
        assertEquals(listOf(2, 1), calls.map { it.second.size })
    }

    @Test
    fun `hidden numbers are never taken for the same person`() {
        val calls = listOf(call(1, "", Kind.Missed, 4, 8), call(2, "", Kind.Missed, 4, 9)).byDay(zone).single().second
        assertEquals(2, calls.size)
    }

    @Test
    fun `from the third digit, the person a number matches is offered`() {
        val people = listOf(Person(1, "a", "Ana", listOf("81 5550 0142"), false), Person(2, "b", "Bruno", listOf("+55 (81) 5550-0177"), true))
        assertNull(people.matching("81"))
        assertEquals("Ana" to "81 5550 0142", people.matching("0142")?.let { it.first.name to it.second })
        assertEquals("Bruno", people.matching("5550017")?.first?.name)
        assertNull(people.matching("999"))
        assertNull("a code is not a number", people.matching("*#06#"))
    }

    @Test
    fun `a number is known however it was written`() {
        val people = listOf(Person(1, "a", "Ana", listOf("81 5550-0142"), false), Person(2, "b", "Help", listOf("190"), false)).byNumber()
        assertEquals("Ana", people.of("+558155500142")?.name)
        assertEquals("Help", people.of("190")?.name)
        assertNull("the end of a short number is not enough", people.of("81 5550 0190"))
        assertNull("a hidden number is nobody", people.of(""))
    }
}
