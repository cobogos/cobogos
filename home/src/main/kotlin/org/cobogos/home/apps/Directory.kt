package org.cobogos.home.apps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract.Contacts
import android.provider.Settings
import org.cobogos.home.R

/** The page of Google with the results for a text. Opening it is the only time that what was typed leaves the phone. */
fun webSearch(text: String): Uri = Uri.Builder().scheme("https").authority("www.google.com").path("search").appendQueryParameter("q", text.trim()).build()

/** What the Shelf searches besides apps. */
interface Directory {
    /** Reads from disk: not for the main thread. */
    fun people(query: String): List<Person>
    fun settings(): List<SettingEntry>
}

class PlatformDirectory(private val context: Context) : Directory {
    override fun people(query: String): List<Person> {
        if (query.isBlank() || context.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return emptyList()
        val uri = Contacts.CONTENT_FILTER_URI.buildUpon().appendPath(query.trim()).build()
        val columns = arrayOf(Contacts._ID, Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY)
        return context.contentResolver.query(uri, columns, null, null, Contacts.DISPLAY_NAME_PRIMARY)?.use { cursor ->
            buildList {
                while (cursor.moveToNext() && size < MOST_PEOPLE) {
                    val name = cursor.getString(2) ?: continue
                    add(Person(name, Contacts.getLookupUri(cursor.getLong(0), cursor.getString(1)).toString()))
                }
            }
        }.orEmpty()
    }

    override fun settings(): List<SettingEntry> = listOf(
        R.string.setting_wifi to Settings.ACTION_WIFI_SETTINGS,
        R.string.setting_bluetooth to Settings.ACTION_BLUETOOTH_SETTINGS,
        R.string.setting_mobile_data to Settings.ACTION_DATA_USAGE_SETTINGS,
        R.string.setting_airplane to Settings.ACTION_AIRPLANE_MODE_SETTINGS,
        R.string.setting_display to Settings.ACTION_DISPLAY_SETTINGS,
        R.string.setting_sound to Settings.ACTION_SOUND_SETTINGS,
        R.string.setting_notifications to Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS,
        R.string.setting_battery to Settings.ACTION_BATTERY_SAVER_SETTINGS,
        R.string.setting_storage to Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
        R.string.setting_apps to Settings.ACTION_APPLICATION_SETTINGS,
        R.string.setting_location to Settings.ACTION_LOCATION_SOURCE_SETTINGS,
        R.string.setting_security to Settings.ACTION_SECURITY_SETTINGS,
        R.string.setting_accessibility to Settings.ACTION_ACCESSIBILITY_SETTINGS,
        R.string.setting_language to Settings.ACTION_LOCALE_SETTINGS,
        R.string.setting_date to Settings.ACTION_DATE_SETTINGS,
        R.string.setting_about to Settings.ACTION_DEVICE_INFO_SETTINGS,
    ).map { (name, action) -> SettingEntry(context.getString(name), action) }

    private companion object {
        const val MOST_PEOPLE = 5
    }
}
