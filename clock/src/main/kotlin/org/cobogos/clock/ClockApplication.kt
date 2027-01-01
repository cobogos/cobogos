package org.cobogos.clock

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.SystemClock
import androidx.core.content.edit
import java.time.Instant
import java.time.ZoneId
import org.cobogos.clock.ring.Notices
import org.cobogos.clock.ring.RingReceiver

/** Makes everything once. All of it works before the phone is first unlocked, because an alarm has to. */
class ClockApplication : Application() {
    val model: ClockModel by lazy { ClockModel(FileStorage(this), AlarmManagerWakeups(this), PhoneTime, ClockTile(this)::show) }

    override fun onCreate() {
        super.onCreate()
        Notices.prepare(this)
    }
}

val Context.clock: ClockModel get() = (applicationContext as ClockApplication).model

object PhoneTime : Time {
    override fun now(): Instant = Instant.now()
    override fun sinceStart() = SystemClock.elapsedRealtime()
    override fun zone(): ZoneId = ZoneId.systemDefault()
}

/** Keeps the state where it can be read before the first unlock. It holds hours and cities, and nothing private. */
private class FileStorage(context: Context) : Storage {
    private val file: SharedPreferences = context.createDeviceProtectedStorageContext().getSharedPreferences("clock", Context.MODE_PRIVATE)
    override fun read(): String? = file.getString("state", null)
    override fun write(text: String) = file.edit { putString("state", text) }
}

private class AlarmManagerWakeups(private val context: Context) : Wakeups {
    private val manager = context.getSystemService(AlarmManager::class.java)

    override fun alarmAt(alarm: Alarm?, at: Instant?) {
        val ring = RingReceiver.intent(context, alarm?.let { Sounding.Alarm(it.id) } ?: Sounding.Alarm(0))
        if (at == null) return manager.cancel(ring)
        // The phone shows this time as its next alarm, and opens the app from there.
        val open = PendingIntent.getActivity(context, 0, Intent(context, ClockActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.setAlarmClock(AlarmManager.AlarmClockInfo(at.toEpochMilli(), open), ring)
    }

    override fun timerAt(sinceStart: Long?) {
        val ring = RingReceiver.intent(context, Sounding.Timer)
        if (sinceStart == null) return manager.cancel(ring)
        manager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, sinceStart, ring)
    }
}
