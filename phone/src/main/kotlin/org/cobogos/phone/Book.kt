package org.cobogos.phone

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.util.Log
import androidx.core.os.bundleOf
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** How many calls are read: some months of them, and quick to read. */
private const val MOST_CALLS = 300

/** The people with a number and the recent calls, as Android keeps them. Read again only when Android says they changed. */
class Book(private val context: Context) {
    private val allPeople = MutableStateFlow<List<Person>?>(null)
    private val allRecent = MutableStateFlow<List<Recent>?>(null)
    val people: StateFlow<List<Person>?> = allPeople
    val recent: StateFlow<List<Recent>?> = allRecent

    /** Follows both for as long as it is not canceled, which is while the app is on screen. */
    suspend fun follow() = coroutineScope {
        launch { changes(Phone.CONTENT_URI).collect { allPeople.value = withContext(Dispatchers.IO) { readPeople() } } }
        launch { changes(CallLog.Calls.CONTENT_URI).collect { allRecent.value = withContext(Dispatchers.IO) { readRecent() } } }
    }

    /** Does [work] on the contacts away from the main thread. The page shows [people] at once, and Android's own soon after. */
    suspend fun keep(people: List<Person>, work: Keeper.() -> Unit) {
        allPeople.value = people
        withContext(Dispatchers.IO) {
            val kept = runCatching { Keeper(context.contentResolver).work() }.onFailure { Log.e("Phone", "The contacts did not change", it) }
            if (kept.isFailure) allPeople.value = readPeople()
        }
    }

    private fun changes(uri: Uri) = callbackFlow {
        val observer = object : ContentObserver(null) { override fun onChange(selfChange: Boolean) { trySend(Unit) } }
        context.contentResolver.registerContentObserver(uri, true, observer)
        send(Unit)
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }.conflate()

    private fun readPeople(): List<Person> {
        val columns = arrayOf(Phone.CONTACT_ID, Phone.LOOKUP_KEY, Phone.DISPLAY_NAME_PRIMARY, Phone.NUMBER, Phone.STARRED)
        val people = LinkedHashMap<Long, Person>()
        context.contentResolver.query(Phone.CONTENT_URI, columns, null, null, "${Phone.SORT_KEY_PRIMARY}, ${Phone._ID}")?.use { row ->
            while (row.moveToNext()) {
                val number = row.getString(3) ?: continue
                val name = row.getString(2) ?: number
                val person = people[row.getLong(0)] ?: Person(row.getLong(0), row.getString(1), name, emptyList(), row.getInt(4) != 0)
                // The same number may come from two accounts.
                if (person.numbers.none { sameNumber(it, number) }) people[person.id] = person.copy(numbers = person.numbers + number)
            }
        }
        return people.values.toList()
    }

    private fun readRecent(): List<Recent> {
        val columns = arrayOf(CallLog.Calls._ID, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, CallLog.Calls.DATE)
        val query = bundleOf(ContentResolver.QUERY_ARG_SQL_SORT_ORDER to "${CallLog.Calls.DATE} DESC", ContentResolver.QUERY_ARG_LIMIT to MOST_CALLS)
        return context.contentResolver.query(CallLog.Calls.CONTENT_URI, columns, query, null)?.use { row ->
            buildList { while (row.moveToNext()) add(row.recent()) }
        }.orEmpty()
    }

    private fun Cursor.recent() = Recent(
        listOf(getLong(0)), getString(1).orEmpty(), getString(2)?.takeIf(String::isNotBlank),
        when (getInt(3)) {
            CallLog.Calls.OUTGOING_TYPE -> Kind.Outgoing
            CallLog.Calls.MISSED_TYPE, CallLog.Calls.VOICEMAIL_TYPE -> Kind.Missed
            CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE -> Kind.Declined
            else -> Kind.Incoming
        },
        Instant.ofEpochMilli(getLong(4)),
    )
}
