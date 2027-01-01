package org.cobogos.clock.ring

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.cobogos.clock.Sounding
import org.cobogos.clock.clock

private const val ALARM = "alarm"

internal fun Intent.putSounding(what: Sounding): Intent = if (what is Sounding.Alarm) putExtra(ALARM, what.id) else this

internal fun Intent.sounding(): Sounding = if (hasExtra(ALARM)) Sounding.Alarm(getIntExtra(ALARM, 0)) else Sounding.Timer

/** The time of an alarm, or the end of the timer. */
class RingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.startForegroundService(Intent(context, RingService::class.java).setAction(RingService.RING).putSounding(intent.sounding()))
    }

    companion object {
        /** One for the alarms, whose next one takes the place of the last, and one for the timer. */
        fun intent(context: Context, what: Sounding): PendingIntent = PendingIntent.getBroadcast(
            context,
            if (what is Sounding.Alarm) 1 else 2,
            Intent(context, RingReceiver::class.java).putSounding(what),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

/** The phone forgets what it was asked to wake up for when it restarts, and a new time or place changes when that is. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in ASKED) context.clock.schedule()
    }

    private companion object {
        val ASKED = setOf(Intent.ACTION_LOCKED_BOOT_COMPLETED, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED)
    }
}
