package org.cobogos.clock.ring

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.compose.ui.graphics.toArgb
import org.cobogos.brise.phonePreferences
import org.cobogos.brise.resolve
import org.cobogos.clock.Alarm
import org.cobogos.clock.ClockActivity
import org.cobogos.clock.R
import org.cobogos.clock.Sounding
import org.cobogos.clock.ui.spell

/** What Clock says outside its own screen. */
internal object Notices {
    const val SOUNDING = 1
    private const val MISSED = 2
    private const val RINGING_CHANNEL = "sounding"
    private const val MISSED_CHANNEL = "missed"

    fun prepare(context: Context) {
        val ringing = NotificationChannel(RINGING_CHANNEL, context.getString(R.string.sounding), NotificationManager.IMPORTANCE_HIGH).apply {
            // The service plays the sound, so that it goes on until it is answered.
            setSound(null, null)
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val missed = NotificationChannel(MISSED_CHANNEL, context.getString(R.string.missed_alarms), NotificationManager.IMPORTANCE_DEFAULT)
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(ringing, missed))
    }

    /** With the phone in use Android shows it as a band, and with the phone locked it opens the whole screen. */
    fun sounding(context: Context, what: Sounding, title: String, line: String): Notification {
        val screen = PendingIntent.getActivity(context, 0, RingActivity.intent(context, what), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun action(name: Int, action: String, number: Int) = Notification.Action.Builder(
            Icon.createWithResource(context, R.drawable.notice),
            context.getString(name),
            PendingIntent.getService(context, number, RingService.answer(context, what, action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
        ).build()
        return Notification.Builder(context, RINGING_CHANNEL)
            .setSmallIcon(R.drawable.notice)
            .setColor(context.phonePreferences().resolve().colorAccentFill.toArgb())
            .setContentTitle(title)
            .setContentText(line)
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setContentIntent(screen)
            .setFullScreenIntent(screen, true)
            .addAction(action(R.string.stop, RingService.STOP, 1))
            .addAction(action(if (what is Sounding.Alarm) R.string.snooze else R.string.one_more_minute, RingService.LATER, 2))
            .build()
    }

    fun missed(context: Context, alarm: Alarm) {
        val open = PendingIntent.getActivity(context, 0, Intent(context, ClockActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notice = Notification.Builder(context, MISSED_CHANNEL)
            .setSmallIcon(R.drawable.notice)
            .setContentTitle(context.getString(R.string.missed_alarm))
            .setContentText(context.spell(alarm.hour, alarm.minute))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(MISSED, notice)
    }
}
