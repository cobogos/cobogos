package org.cobogos.settings

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** How long nothing has to change before the values are read again. While a slider moves, its own changes come back late. */
private const val REST = 250L

/** What Android calls a setting, which of its tables it is in, and what it is before anyone changes it. */
enum class Key(val table: Table, val id: String, val factory: String) {
    Brightness(Table.System, Settings.System.SCREEN_BRIGHTNESS, "102"),
    BrightnessAuto(Table.System, Settings.System.SCREEN_BRIGHTNESS_MODE, "0"),
    Rotation(Table.System, Settings.System.ACCELEROMETER_ROTATION, "0"),
    Timeout(Table.System, Settings.System.SCREEN_OFF_TIMEOUT, "60000"),
    TextSize(Table.System, Settings.System.FONT_SCALE, "1.0"),
    Bold(Table.Secure, "font_weight_adjustment", "0"),
    Night(Table.Secure, "night_display_activated", "0"),
    NightWhen(Table.Secure, "night_display_auto_mode", "0"),
    Warmth(Table.Secure, "night_display_color_temperature", "2850"),
}

enum class Table { System, Secure }

/** Between what Android keeps and where a slider is, from 0 to 1. */
enum class Scale {
    /** The eye tells dark tones apart better than light ones, so Android gives them more of the slider: the curve of HLG. */
    Light {
        override fun share(value: String): Float {
            val light = ((value.toFloatOrNull() ?: 0f) - LEAST) / (MOST - LEAST) * 12
            return if (light <= 1) sqrt(light.coerceAtLeast(0f)) * 0.5f else 0.17883277f * ln(light - 0.28466892f) + 0.55991073f
        }
        override fun value(share: Float): String {
            val light = if (share <= 0.5f) share * share * 4 else exp((share - 0.55991073f) / 0.17883277f) + 0.28466892f
            return (LEAST + light.coerceIn(0f, 12f) / 12 * (MOST - LEAST)).roundToInt().toString()
        }
    },

    /** The seven sizes of Android, at the same distance from each other. */
    Text {
        private val sizes = listOf(0.85f, 1f, 1.15f, 1.3f, 1.5f, 1.8f, 2f)
        override fun share(value: String): Float {
            val size = value.toFloatOrNull() ?: 1f
            return sizes.indices.minBy { abs(sizes[it] - size) } / (sizes.size - 1f)
        }
        override fun value(share: Float) = sizes[(share * (sizes.size - 1)).roundToInt()].toString()
    },

    /** In kelvins, where less is warmer. */
    Warmth {
        override fun share(value: String) = ((COLDEST - (value.toFloatOrNull() ?: COLDEST)) / (COLDEST - WARMEST)).coerceIn(0f, 1f)
        override fun value(share: Float) = (COLDEST - share * (COLDEST - WARMEST)).roundToInt().toString()
    }, ;

    abstract fun share(value: String): Float
    abstract fun value(share: Float): String

    private companion object {
        const val LEAST = 1f
        const val MOST = 255f
        const val WARMEST = 2596f
        const val COLDEST = 4082f
    }
}

/** The values of the settings, as they are now. Reading one in a composition follows it. */
interface Values {
    operator fun get(key: Key): String
    operator fun set(key: Key, value: String)
    /** Whether the phone can do it. */
    fun has(key: Key): Boolean = true
}

/** The ones of the phone. */
class PhoneValues(private val context: Context) : Values {
    private val resolver: ContentResolver = context.contentResolver
    private var known by mutableStateOf(emptyMap<Key, String>())
    private val waiting = LinkedHashMap<Key, String>()
    private val written = Channel<Unit>(Channel.CONFLATED)
    private val missing = buildSet {
        if (context.getSystemService(SensorManager::class.java).getDefaultSensor(Sensor.TYPE_LIGHT) == null) add(Key.BrightnessAuto)
        if (!flag("config_nightDisplayAvailable")) addAll(listOf(Key.Night, Key.NightWhen, Key.Warmth))
    }

    override fun get(key: Key) = known[key] ?: key.factory
    override fun has(key: Key) = key !in missing

    /** The screen shows it at once, and Android has it soon after. Of several values of one setting, only the last is sure to be written. */
    override fun set(key: Key, value: String) {
        if (get(key) == value) return
        known = known + (key to value)
        synchronized(waiting) { waiting[key] = value }
        written.trySend(Unit)
    }

    /** Writes what is changed here and reads what is changed elsewhere, until it is canceled: while the app is on screen. */
    suspend fun follow() = coroutineScope {
        launch(Dispatchers.IO) { for (one in written) write() }
        known = withContext(Dispatchers.IO) { read() }
        changes().collectLatest {
            delay(REST)
            known = withContext(Dispatchers.IO) { read() }
        }
    }

    /** Also what was changed just before the app left the screen. */
    fun write() {
        val now = synchronized(waiting) { waiting.toMap().also { waiting.clear() } }
        for ((key, value) in now) try {
            if (key.table == Table.System) Settings.System.putString(resolver, key.id, value) else Settings.Secure.putString(resolver, key.id, value)
        } catch (error: SecurityException) {
            Log.w("Settings", "not allowed to change ${key.id}", error)
            known = known - key
        }
    }

    private fun read() = Key.entries.mapNotNull { key ->
        (if (key.table == Table.System) Settings.System.getString(resolver, key.id) else Settings.Secure.getString(resolver, key.id))?.let { key to it }
    }.toMap()

    private fun changes() = callbackFlow {
        val observer = object : ContentObserver(null) { override fun onChange(selfChange: Boolean) { trySend(Unit) } }
        Key.entries.forEach { resolver.registerContentObserver(it.uri, false, observer) }
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.conflate()

    private val Key.uri: Uri get() = if (table == Table.System) Settings.System.getUriFor(id) else Settings.Secure.getUriFor(id)

    /** Private to Android, so it is asked for by its name. */
    private fun flag(name: String) = context.resources.getIdentifier(name, "bool", "android").let { it != 0 && context.resources.getBoolean(it) }
}
