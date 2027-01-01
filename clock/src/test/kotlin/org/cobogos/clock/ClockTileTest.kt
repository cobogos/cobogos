package org.cobogos.clock

import android.content.Context
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import org.cobogos.tiles.TileActionIcon
import org.cobogos.tiles.TileContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClockTileTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val time = FakeTime()
    private val shown = mutableListOf<Glance>()
    private val model = ClockModel(MemoryStorage(), FakeWakeups(), time, shown::add)

    @Test fun `a timer comes before an alarm, and says when it ends`() {
        model.save(Alarm(1, 7, 0))
        model.startTimer(300_000)
        assertEquals(Glance.Running(Instant.ofEpochMilli(time.wall + 300_000)), shown.last())
    }

    @Test fun `a paused timer keeps what is left`() {
        model.startTimer(300_000)
        time.pass(60_000)
        model.holdTimer()
        assertEquals(Glance.Paused(240_000), shown.last())
        val tile = context.tileContent(shown.last()) as TileContent.Value
        assertEquals("4:00" to null, tile.value to tile.endsAt)
        assertEquals(TileActionIcon.Play, tile.action?.icon)
    }

    @Test fun `without a timer it is the next alarm, with its day`() {
        model.save(Alarm(1, 7, 0, setOf(DayOfWeek.MONDAY)))
        val next = shown.last() as Glance.Next
        assertEquals(DayOfWeek.MONDAY, next.at.dayOfWeek)
        assertEquals("Alarm, Mon", (context.tileContent(next) as TileContent.Value).label)
    }

    @Test fun `an alarm that repeats moves to its next day when it is answered`() {
        model.save(Alarm(1, 7, 0, DayOfWeek.entries.toSet()))
        val first = (shown.last() as Glance.Next).at
        time.pass(first.toInstant().toEpochMilli() - time.wall)
        model.due(Sounding.Alarm(1), null)
        assertEquals(first.plusDays(1), (shown.last() as Glance.Next).at)
    }

    @Test fun `with nothing to say the icon comes back`() {
        model.startTimer(300_000)
        model.cancelTimer()
        assertEquals(Glance.Nothing, shown.last())
        assertNull(context.tileContent(Glance.Nothing))
    }

    @Test fun `the hour of an alarm is the one of the place`() {
        val state = ClockState(alarms = listOf(Alarm(1, 7, 0)))
        val next = state.glance(time.now(), 0, ZoneId.of("America/Recife")) as Glance.Next
        assertEquals(7, next.at.hour)
    }
}
