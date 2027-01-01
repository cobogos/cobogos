package org.cobogos.phone.call

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.CallLog.Calls
import android.provider.ContactsContract.PhoneLookup
import android.telecom.TelecomManager
import android.text.format.DateFormat
import android.util.Log
import androidx.compose.ui.graphics.toArgb
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.cobogos.brise.phonePreferences
import org.cobogos.brise.resolve
import org.cobogos.phone.R
import org.cobogos.phone.numberSpeller
import org.cobogos.phone.phone

/** A call nobody answered and nobody has seen. [number] is empty when it was hidden. */
data class MissedCall(val number: String, val name: String?, val at: Long)

/** The calls of one number, as one thing to say. */
data class MissedFrom(val number: String, val name: String?, val last: Long, val count: Int)

fun List<MissedCall>.byNumber(): List<MissedFrom> = groupBy { it.number }
    .map { (number, calls) -> MissedFrom(number, calls.firstNotNullOfOrNull { it.name }, calls.maxOf { it.at }, calls.size) }
    .sortedByDescending { it.last }

/** The missed calls nobody has seen. They are in the call log of Android: one notification for each number, from which Home makes the Tile. */
internal object Missed {
    private const val ID = 2
    private const val UNSEEN = "${Calls.TYPE} = ${Calls.MISSED_TYPE} AND ${Calls.NEW} = 1"

    /** Says what the call log has, and takes away what it no longer has. */
    fun show(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val missed = read(context).byNumber()
        val tags = missed.map { it.number }.toSet()
        manager.activeNotifications.filter { it.id == ID && it.tag !in tags }.forEach { manager.cancel(it.tag, ID) }
        val speller = context.numberSpeller()
        missed.forEach { manager.notify(it.number, ID, notification(context, it, speller)) }
    }

    /** Marks the calls of [number] as seen, or all of them. */
    fun seen(context: Context, number: String? = null) {
        val values = ContentValues().apply { put(Calls.NEW, 0); put(Calls.IS_READ, 1) }
        runCatching {
            if (number == null) context.contentResolver.update(Calls.CONTENT_URI, values, UNSEEN, null)
            else context.contentResolver.update(Calls.CONTENT_URI, values, "$UNSEEN AND ${Calls.NUMBER} = ?", arrayOf(number))
        }.onFailure { Log.e("Phone", "The missed calls stay unseen", it) }
        show(context)
    }

    private fun read(context: Context): List<MissedCall> = runCatching {
        context.contentResolver.query(Calls.CONTENT_URI, arrayOf(Calls.NUMBER, Calls.CACHED_NAME, Calls.DATE), UNSEEN, null, null)?.use { row ->
            buildList {
                while (row.moveToNext()) {
                    val number = row.getString(0).orEmpty()
                    add(MissedCall(number, row.getString(1)?.takeIf(String::isNotBlank) ?: nameOf(context, number), row.getLong(2)))
                }
            }
        }
    }.getOrNull().orEmpty()

    private fun nameOf(context: Context, number: String): String? {
        if (number.isEmpty()) return null
        return context.contentResolver.query(Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)), arrayOf(PhoneLookup.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    }

    private fun notification(context: Context, from: MissedFrom, spell: (String) -> String): Notification {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        // The number is in the address, so that the intents of two people are not the same one.
        val who = Uri.fromParts("tel", from.number, null)
        val recent = Intent(Intent.ACTION_VIEW).setType(Calls.CONTENT_TYPE).setPackage(context.packageName)
        val time = DateFormat.getTimeFormat(context).format(Date(from.last))
        fun does(action: String) = PendingIntent.getBroadcast(context, 0, Intent(action, who, context, SeenReceiver::class.java), flags)
        return Notification.Builder(context, Notices.MISSED_CHANNEL)
            .setSmallIcon(R.drawable.notice)
            .setColor(context.phonePreferences().resolve().colorAccentFill.toArgb())
            .setContentTitle(from.name ?: from.number.ifEmpty { null }?.let(spell) ?: context.getString(R.string.hidden_number))
            .setContentText(context.resources.getQuantityString(R.plurals.missed_calls, from.count, from.count, time))
            .setNumber(from.count)
            .setWhen(from.last)
            .setCategory(Notification.CATEGORY_MISSED_CALL)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(context, 2, recent, flags))
            .setDeleteIntent(does(SeenReceiver.SEEN))
            .apply {
                if (from.number.isNotEmpty()) {
                    addAction(Notification.Action.Builder(null, context.getString(R.string.call), does(SeenReceiver.CALL)).build())
                    val message = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", from.number, null))
                    addAction(Notification.Action.Builder(null, context.getString(R.string.message), PendingIntent.getActivity(context, 3, message, flags)).build())
                }
            }
            .build()
    }
}

/** Android says that a call was missed. What it says is not trusted: what counts is the call log. */
class MissedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == TelecomManager.ACTION_SHOW_MISSED_CALLS_NOTIFICATION) away(context) { Missed.show(context) }
    }
}

/** What is done with the notification of a missed call. */
class SeenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val number = intent.data?.schemeSpecificPart.orEmpty()
        if (intent.action == CALL) context.getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", number, null), Bundle())
        away(context) { Missed.seen(context, number) }
    }

    internal companion object {
        const val SEEN = "org.cobogos.phone.SEEN"
        const val CALL = "org.cobogos.phone.CALL_BACK"
    }
}

/** Does [work] away from the main thread, and lets Android stop the app only after it. */
private fun BroadcastReceiver.away(context: Context, work: () -> Unit) {
    val result = goAsync()
    context.phone.scope.launch(Dispatchers.IO) { try { work() } finally { result.finish() } }
}
