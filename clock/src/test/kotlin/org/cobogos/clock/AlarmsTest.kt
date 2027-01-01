package org.cobogos.clock

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmsTest {
    private val recife = ZoneId.of("America/Recife")
    private fun at(text: String, zone: ZoneId = recife): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()
    // A Friday.
    private val now = at("2027-01-01T07:00")

    @Test fun `an alarm sounds today while its time has not passed, and tomorrow after it`() {
        assertEquals(at("2027-01-01T07:30"), Alarm(1, 7, 30).next(now, recife))
        assertEquals(at("2027-01-02T06:30"), Alarm(1, 6, 30).next(now, recife))
        assertEquals(at("2027-01-02T07:00"), Alarm(1, 7, 0).next(now, recife))
    }

    @Test fun `with days, it waits for the next of them`() {
        assertEquals(at("2027-01-04T06:30"), Alarm(1, 6, 30, WORK_DAYS).next(now, recife))
        assertEquals(at("2027-01-08T06:30"), Alarm(1, 6, 30, setOf(DayOfWeek.FRIDAY)).next(now, recife))
    }

    @Test fun `one that is off never sounds`() = assertNull(Alarm(1, 7, 30, on = false).next(now, recife))

    @Test fun `snooze comes before the next day, and only while it lasts`() {
        val alarm = Alarm(1, 6, 55, WORK_DAYS).snoozed(now)
        assertEquals(at("2027-01-01T07:10"), alarm.next(now, recife))
        assertEquals(at("2027-01-04T06:55"), alarm.next(at("2027-01-01T07:11"), recife))
    }

    @Test fun `stopping turns off the one without days and keeps the other`() {
        assertFalse(Alarm(1, 7, 0).stopped().on)
        assertTrue(Alarm(1, 7, 0, WORK_DAYS).snoozed(now).stopped().on)
        assertNull(Alarm(1, 7, 0, WORK_DAYS).snoozed(now).stopped().snoozedUntil)
    }

    @Test fun `an hour the clocks skip sounds right after they do`() {
        val lisbon = ZoneId.of("Europe/Lisbon")
        // On 2027-03-28 the clocks go from 01:00 to 02:00.
        assertEquals(at("2027-03-28T02:30", lisbon), Alarm(1, 1, 30).next(at("2027-03-28T00:10", lisbon), lisbon))
    }

    @Test fun `the first of all is found`() {
        val alarms = listOf(Alarm(1, 9, 0), Alarm(2, 8, 0), Alarm(3, 7, 30, on = false))
        assertEquals(2, alarms.first(now, recife)?.first?.id)
        assertNull(emptyList<Alarm>().first(now, recife))
    }
}
