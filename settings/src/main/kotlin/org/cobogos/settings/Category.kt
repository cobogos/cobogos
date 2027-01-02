package org.cobogos.settings

import android.provider.Settings
import androidx.annotation.StringRes
import java.text.Normalizer
import org.cobogos.brise.BriseIcon
import org.cobogos.brise.BriseIcons

/** A screen of another app. */
sealed interface Screen {
    /** The one of LineageOS that answers to [action]. Each is a Leak, until Settings has its own. */
    data class Lineage(val action: String, val app: String? = "com.android.settings") : Screen

    /** The one of LineageOS that answers to no action of its own. */
    data class LineageClass(val name: String) : Screen

    /** One that is already in Brise. */
    data class Brise(val action: String, val app: String) : Screen
}

/** One line of a section. */
sealed interface Entry {
    @get:StringRes val name: Int
    @get:StringRes val detail: Int? get() = null
}

/** A setting changed in a screen of its own. */
class Opens(override val name: Int, val screen: Screen, override val detail: Int? = null) : Entry

/** A setting changed where it is. Android keeps its value under [key]. */
sealed interface Control : Entry { val key: Key }

/** Yes or no. */
class Switch(override val name: Int, override val key: Key, override val detail: Int? = null, val on: String = "1", val off: String = "0") : Control

/** One of a few values, each with its name. */
class Pick(override val name: Int, override val key: Key, val options: List<Pair<String, Int>>) : Control

/** More or less of something. With a [sample], the text in it grows with the value. */
class Slide(override val name: Int, override val key: Key, val scale: Scale, @param:StringRes val sample: Int? = null) : Control

class Section(val icon: BriseIcon, @param:StringRes val name: Int, val entries: List<Entry>)

/** The categories, in the order they are shown, as docs/brise/navigation.md draws them. */
enum class Category(val icon: BriseIcon, @param:StringRes val title: Int, @param:StringRes val detail: Int, vararg val sections: Section) {
    Network(
        BriseIcons.Network, R.string.network, R.string.network_detail,
        Section(BriseIcons.Wifi, R.string.wifi, listOf(
            lineage(R.string.wifi_networks, "android.settings.NETWORK_PROVIDER_SETTINGS"),
            lineage(R.string.wifi_saved, "android.settings.WIFI_SAVED_NETWORK_SETTINGS"),
            lineage(R.string.wifi_options, Settings.ACTION_WIFI_IP_SETTINGS),
        )),
        Section(BriseIcons.Data, R.string.mobile, listOf(
            lineage(R.string.mobile_network, Settings.ACTION_NETWORK_OPERATOR_SETTINGS),
            lineage(R.string.data_usage, Settings.ACTION_DATA_USAGE_SETTINGS),
            lineage(R.string.data_saver, "android.settings.DATA_SAVER_SETTINGS"),
        )),
        Section(BriseIcons.Bluetooth, R.string.bluetooth, listOf(
            lineage(R.string.bluetooth_devices, Settings.ACTION_BLUETOOTH_SETTINGS),
            lineage(R.string.cast, Settings.ACTION_CAST_SETTINGS),
            lineage(R.string.nfc, Settings.ACTION_NFC_SETTINGS),
        )),
        Section(BriseIcons.Hotspot, R.string.sharing, listOf(
            lineage(R.string.hotspot, "android.settings.TETHER_SETTINGS", R.string.hotspot_detail),
            lineage(R.string.vpn, Settings.ACTION_VPN_SETTINGS),
            lineage(R.string.printing, Settings.ACTION_PRINT_SETTINGS),
        )),
    ),
    Personalization(
        BriseIcons.Personal, R.string.personalization, R.string.personalization_detail,
        Section(BriseIcons.Theme, R.string.look, listOf(Opens(R.string.look_all, Screen.Brise("org.cobogos.action.PERSONALIZATION", "org.cobogos.home"), R.string.look_all_detail))),
        Section(BriseIcons.Sound, R.string.sounds, listOf(lineage(R.string.sounds_all, Settings.ACTION_SOUND_SETTINGS))),
    ),
    Display(
        BriseIcons.Display, R.string.display, R.string.display_detail,
        Section(BriseIcons.Display, R.string.screen, listOf(
            Slide(R.string.brightness, Key.Brightness, Scale.Light),
            Switch(R.string.brightness_auto, Key.BrightnessAuto, R.string.brightness_auto_detail),
            Switch(R.string.rotation, Key.Rotation),
            Pick(R.string.timeout, Key.Timeout, listOf("30000" to R.string.seconds_30, "60000" to R.string.minute_1, "120000" to R.string.minutes_2, "300000" to R.string.minutes_5)),
            lineage(R.string.color_mode, "android.settings.COLOR_MODE_SETTINGS"),
            lineage(R.string.screen_more, Settings.ACTION_DISPLAY_SETTINGS),
        )),
        Section(BriseIcons.Accessibility, R.string.text, listOf(
            Slide(R.string.text_size, Key.TextSize, Scale.Text, R.string.text_sample),
            Switch(R.string.bold, Key.Bold, on = "300"),
            lineage(R.string.text_more, "android.settings.TEXT_READING_SETTINGS"),
        )),
        Section(BriseIcons.Eyeoff, R.string.night, listOf(
            Switch(R.string.night_light, Key.Night, R.string.night_light_detail),
            Pick(R.string.night_when, Key.NightWhen, listOf("0" to R.string.by_hand, "2" to R.string.at_sunset, "1" to R.string.set_hours)),
            lineage(R.string.night_hours, Settings.ACTION_NIGHT_DISPLAY_SETTINGS),
            Slide(R.string.warmth, Key.Warmth, Scale.Warmth),
        )),
    ),
    Notifications(
        BriseIcons.Bell, R.string.notifications, R.string.notifications_detail,
        Section(BriseIcons.Apps, R.string.apps, listOf(
            lineage(R.string.app_notifications, Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS),
            lineage(R.string.conversations, "android.settings.CONVERSATION_SETTINGS"),
            lineage(R.string.bubbles, "android.settings.NOTIFICATION_BUBBLE_SETTINGS"),
            lineage(R.string.history, "android.settings.NOTIFICATION_HISTORY"),
            lineage(R.string.notifications_more, "android.settings.NOTIFICATION_SETTINGS"),
        )),
        Section(BriseIcons.Dnd, R.string.quiet, listOf(lineage(R.string.dnd, "android.settings.ZEN_MODE_SETTINGS", R.string.dnd_detail))),
        Section(BriseIcons.Lock, R.string.lock_screen, listOf(
            lineage(R.string.lock_notifications, "android.settings.LOCK_SCREEN_NOTIFICATIONS_SETTINGS"),
            lineage(R.string.lock_screen_all, "android.settings.LOCK_SCREEN_SETTINGS"),
        )),
    ),
    Apps(
        BriseIcons.Apps, R.string.apps, R.string.apps_detail,
        Section(BriseIcons.Apps, R.string.installed, listOf(
            lineage(R.string.all_apps, Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
            lineage(R.string.special_access, "android.settings.SPECIAL_ACCESS_SETTINGS"),
        )),
        Section(BriseIcons.Check, R.string.defaults, listOf(
            lineage(R.string.default_apps, Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS, app = null),
            lineage(R.string.links, "android.settings.MANAGE_DOMAIN_URLS"),
        )),
    ),
    Battery(
        BriseIcons.Battery, R.string.battery, R.string.battery_detail,
        Section(BriseIcons.Battery, R.string.battery, listOf(lineage(R.string.battery_saver, Settings.ACTION_BATTERY_SAVER_SETTINGS, R.string.battery_saver_detail))),
        Section(BriseIcons.Timer, R.string.usage, listOf(lineage(R.string.battery_usage, "android.intent.action.POWER_USAGE_SUMMARY"))),
    ),
    Privacy(
        BriseIcons.Privacy, R.string.privacy, R.string.privacy_detail,
        Section(BriseIcons.Lock, R.string.lock, listOf(lineage(R.string.screen_lock, Settings.ACTION_SECURITY_SETTINGS))),
        Section(BriseIcons.Privacy, R.string.permissions, listOf(
            lineage(R.string.permissions_all, Settings.ACTION_PRIVACY_SETTINGS, R.string.permissions_all_detail),
            lineage(R.string.location, Settings.ACTION_LOCATION_SOURCE_SETTINGS),
        )),
        Section(BriseIcons.Emergency, R.string.emergency, listOf(
            lineage(R.string.emergency_call, "android.settings.EMERGENCY_SETTINGS"),
            lineage(R.string.emergency_owner, "android.telephony.action.EMERGENCY_ASSISTANCE", app = null),
        )),
    ),
    Accessibility(
        BriseIcons.Accessibility, R.string.accessibility, R.string.accessibility_detail,
        Section(BriseIcons.Eyeoff, R.string.seeing, listOf(
            lineage(R.string.accessibility_all, Settings.ACTION_ACCESSIBILITY_SETTINGS),
            lineage(R.string.magnify, "android.settings.MAGNIFICATION_SETTINGS"),
            lineage(R.string.contrast, "android.settings.ACCESSIBILITY_COLOR_CONTRAST_SETTINGS"),
            lineage(R.string.inversion, "android.settings.COLOR_INVERSION_SETTINGS"),
            lineage(R.string.extra_dim, "android.settings.REDUCE_BRIGHT_COLORS_SETTINGS"),
        )),
        Section(BriseIcons.Sound, R.string.hearing, listOf(
            lineage(R.string.captions, Settings.ACTION_CAPTIONING_SETTINGS),
            lineage(R.string.hearing_devices, "android.settings.HEARING_DEVICES_SETTINGS"),
            lineage(R.string.flash, "android.settings.FLASH_NOTIFICATIONS_SETTINGS"),
        )),
        Section(BriseIcons.Personal, R.string.touch, listOf(lineage(R.string.one_handed, "android.settings.action.ONE_HANDED_SETTINGS"))),
    ),
    System(
        BriseIcons.System, R.string.system, R.string.system_detail,
        Section(BriseIcons.System, R.string.general, listOf(
            lineage(R.string.language, "android.settings.LANGUAGE_SETTINGS"),
            lineage(R.string.date, Settings.ACTION_DATE_SETTINGS),
            lineage(R.string.keyboard, Settings.ACTION_INPUT_METHOD_SETTINGS),
            lineage(R.string.accounts, Settings.ACTION_SYNC_SETTINGS),
            lineage(R.string.users, "android.settings.USER_SETTINGS"),
        )),
        Section(BriseIcons.Restart, R.string.updates, listOf(lineage(R.string.system_updates, "android.settings.SYSTEM_UPDATE_SETTINGS", app = null))),
        Section(BriseIcons.Storage, R.string.storage, listOf(lineage(R.string.storage_all, Settings.ACTION_INTERNAL_STORAGE_SETTINGS))),
        Section(BriseIcons.Trash, R.string.reset, listOf(Opens(R.string.reset_all, Screen.LineageClass("com.android.settings.Settings\$SystemDashboardActivity")))),
    ),
    About(
        BriseIcons.About, R.string.about, R.string.about_detail,
        Section(BriseIcons.About, R.string.about, listOf(lineage(R.string.about_phone, Settings.ACTION_DEVICE_INFO_SETTINGS, R.string.about_phone_detail))),
    ),
}

private fun lineage(@StringRes name: Int, action: String, @StringRes detail: Int? = null, app: String? = "com.android.settings") = Opens(name, Screen.Lineage(action, app), detail)

/** What a search finds: a category, or a setting by its own name and where it is. */
data class Found(val category: Category, val section: Int?, val name: String, val detail: String)

/** Everything there is to find, in the language of the phone. [say] gives the words of a resource. */
class Index(say: (Int) -> String) {
    private class Line(val found: Found, val words: String)

    private val lines = Category.entries.map { Line(Found(it, null, say(it.title), say(it.detail)), plain("${say(it.title)} ${say(it.detail)}")) } +
        Category.entries.flatMap { category ->
            category.sections.flatMapIndexed { at, section ->
                // A section named as its category says nothing more.
                val where = if (say(section.name) == say(category.title)) say(category.title) else "${say(category.title)}, ${say(section.name)}"
                section.entries.map { Line(Found(category, at, say(it.name), where), plain("${say(it.name)} ${it.detail?.let(say).orEmpty()}")) }
            }
        }

    /** The categories first. Nothing written finds every category, and no setting. */
    fun find(text: String): List<Found> {
        val wanted = plain(text).split(' ').filter(String::isNotEmpty)
        if (wanted.isEmpty()) return lines.filter { it.found.section == null }.map { it.found }
        return lines.filter { line -> wanted.all(line.words::contains) }.map { it.found }
    }
}

private val MARKS = Regex("\\p{Mn}+")

/** Without capitals or accents, so that "audicao" finds "Audição". */
private fun plain(text: String) = Normalizer.normalize(text, Normalizer.Form.NFD).replace(MARKS, "").lowercase()
