package org.cobogos.phone.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.toArgb
import org.cobogos.brise.phonePreferences
import org.cobogos.brise.resolve
import org.cobogos.phone.Call
import org.cobogos.phone.R
import org.cobogos.phone.Stage
import org.cobogos.phone.phone

/** What Phone says outside its own screens. The system draws it: a band when a call arrives, and the label at the top while it goes on. */
internal object Notices {
    const val CALL = 1
    const val MISSED_CHANNEL = "missed"
    private const val INCOMING_CHANNEL = "incoming"
    private const val ONGOING_CHANNEL = "ongoing"

    fun prepare(context: Context) {
        val incoming = NotificationChannel(INCOMING_CHANNEL, context.getString(R.string.incoming_calls), NotificationManager.IMPORTANCE_HIGH).apply {
            // Android rings.
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val ongoing = NotificationChannel(ONGOING_CHANNEL, context.getString(R.string.calls_under_way), NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null) }
        val missed = NotificationChannel(MISSED_CHANNEL, context.getString(R.string.missed_channel), NotificationManager.IMPORTANCE_DEFAULT)
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(incoming, ongoing, missed))
    }

    fun call(context: Context, call: Call): Notification {
        val arriving = call.stage == Stage.Incoming
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(context, 0, CallActivity.intent(context), flags)
        val end = PendingIntent.getBroadcast(context, 0, Intent(context, EndReceiver::class.java), flags)
        val person = Person.Builder().setName(call.name ?: call.number.ifEmpty { context.getString(R.string.hidden_number) }).setImportant(true).build()
        val style = if (arriving) {
            Notification.CallStyle.forIncomingCall(person, end, PendingIntent.getActivity(context, 1, CallActivity.intent(context, answer = true), flags))
        } else {
            Notification.CallStyle.forOngoingCall(person, end)
        }
        return Notification.Builder(context, if (arriving && !context.phone.calls.inSight) INCOMING_CHANNEL else ONGOING_CHANNEL)
            .setSmallIcon(R.drawable.notice)
            .setColor(context.phonePreferences().resolve().colorAccentFill.toArgb())
            .setContentText(context.getString(when (call.stage) { Stage.Incoming -> R.string.incoming_call; Stage.Held -> R.string.on_hold; Stage.Dialing -> R.string.calling; else -> R.string.in_call }))
            .setCategory(Notification.CATEGORY_CALL)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setContentIntent(open)
            .setStyle(style)
            .apply {
                if (arriving) setFullScreenIntent(open, true)
                if (call.stage == Stage.Active && call.since != null) setWhen(call.since.toEpochMilli()).setShowWhen(true).setUsesChronometer(true)
                // Without this the label in the status bar counts from when the call arrived.
                else setWhen(0)
            }
            .build()
    }
}

/** Decline, or End call, from the notification. */
class EndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val calls = context.phone.calls
        if (calls.calls.value.front?.stage == Stage.Incoming) calls.decline() else calls.hangUp()
    }
}
