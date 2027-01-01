package org.cobogos.phone

import android.content.ContentProviderOperation
import android.content.ContentProviderOperation.newDelete
import android.content.ContentProviderOperation.newInsert
import android.content.ContentProviderOperation.newUpdate
import android.content.ContentResolver
import android.content.ContentUris
import android.os.Build
import android.provider.ContactsContract
import android.provider.ContactsContract.AggregationExceptions
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts

/**
 * Writes people in the contacts of Android. It touches only names and numbers: what else is known of someone stays.
 * Android joins one person from several accounts, so a number can be in more than one of them.
 */
class Keeper(private val resolver: ContentResolver) {
    fun add(draft: Draft) = apply(raw(draft.name, draft.numbers.filter(String::isNotBlank), 0))

    fun edit(person: Person, draft: Draft) {
        val accounts = accountsOf(person.id)
        val own = accounts.firstOrNull { it.second !in readOnly() }?.first
        val numbers = changes(person.numbers, draft.numbers)
        val work = ArrayList<ContentProviderOperation>()
        rows(person.id, Phone.CONTENT_ITEM_TYPE).forEach { (row, number) ->
            val now = numbers.changed.firstOrNull { sameNumber(it.first, number) }?.second
            if (now != null) work += newUpdate(row(row)).withValue(Phone.NUMBER, now).build()
            else if (numbers.removed.any { sameNumber(it, number) }) work += newDelete(row(row)).build()
        }
        val name = draft.name.trim().takeIf { it != person.name }
        if (name != null) rows(person.id, StructuredName.CONTENT_ITEM_TYPE).forEach { (row, _) -> work += newUpdate(row(row)).withValue(StructuredName.DISPLAY_NAME, name).build() }
        if (own != null) {
            numbers.added.forEach { work += newInsert(Data.CONTENT_URI).withValue(Data.RAW_CONTACT_ID, own).number(it).build() }
        } else if (name != null || numbers.added.isNotEmpty()) {
            // Every account of this person can only be read. What is new goes beside them, as the same person.
            val first = work.size
            work += raw(draft.name, numbers.added, first)
            accounts.forEach { (id, _) ->
                work += newUpdate(AggregationExceptions.CONTENT_URI)
                    .withValue(AggregationExceptions.TYPE, AggregationExceptions.TYPE_KEEP_TOGETHER)
                    .withValue(AggregationExceptions.RAW_CONTACT_ID1, id)
                    .withValueBackReference(AggregationExceptions.RAW_CONTACT_ID2, first).build()
            }
        }
        if (work.isNotEmpty()) apply(work)
    }

    fun favorite(person: Person, on: Boolean) {
        apply(arrayListOf(newUpdate(ContentUris.withAppendedId(Contacts.CONTENT_URI, person.id)).withValue(Contacts.STARRED, if (on) 1 else 0).build()))
    }

    fun delete(person: Person) = apply(arrayListOf(newDelete(Contacts.getLookupUri(person.id, person.key)).build()))

    private fun apply(work: ArrayList<ContentProviderOperation>) { resolver.applyBatch(ContactsContract.AUTHORITY, work) }

    /** Someone new, in the account the user chose for new people. [first] is how much work comes before. */
    private fun raw(name: String, numbers: List<String>, first: Int): ArrayList<ContentProviderOperation> {
        val account = if (Build.VERSION.SDK_INT >= 36) RawContacts.DefaultAccount.getDefaultAccountForNewContacts(resolver).account else null
        return arrayListOf(
            newInsert(RawContacts.CONTENT_URI).withValue(RawContacts.ACCOUNT_TYPE, account?.type).withValue(RawContacts.ACCOUNT_NAME, account?.name).build(),
            newInsert(Data.CONTENT_URI).withValueBackReference(Data.RAW_CONTACT_ID, first).withValue(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE).withValue(StructuredName.DISPLAY_NAME, name.trim()).build(),
        ).also { work -> numbers.mapTo(work) { newInsert(Data.CONTENT_URI).withValueBackReference(Data.RAW_CONTACT_ID, first).number(it.trim()).build() } }
    }

    private fun ContentProviderOperation.Builder.number(number: String) =
        withValue(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE).withValue(Phone.NUMBER, number).withValue(Phone.TYPE, Phone.TYPE_MOBILE)

    private fun row(id: Long) = ContentUris.withAppendedId(Data.CONTENT_URI, id)

    /** The rows of one kind, with what each says. */
    private fun rows(person: Long, kind: String): List<Pair<Long, String>> =
        resolver.query(Data.CONTENT_URI, arrayOf(Data._ID, Data.DATA1), "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} = ?", arrayOf("$person", kind), null)?.use { row ->
            buildList { while (row.moveToNext()) add(row.getLong(0) to row.getString(1).orEmpty()) }
        }.orEmpty()

    private fun accountsOf(person: Long): List<Pair<Long, String?>> =
        resolver.query(RawContacts.CONTENT_URI, arrayOf(RawContacts._ID, RawContacts.ACCOUNT_TYPE), "${RawContacts.CONTACT_ID} = ? AND ${RawContacts.DELETED} = 0", arrayOf("$person"), null)?.use { row ->
            buildList { while (row.moveToNext()) add(row.getLong(0) to row.getString(1)) }
        }.orEmpty()

    /** The kinds of account whose people only their own app can change, as those of a messaging app. */
    private fun readOnly(): Set<String> =
        ContentResolver.getSyncAdapterTypes().filter { it.authority == ContactsContract.AUTHORITY && !it.supportsUploading() }.map { it.accountType }.toSet()
}
