package org.cobogos.phone.call

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import android.telephony.PhoneNumberUtils
import android.telephony.SubscriptionManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.telephony.emergency.EmergencyNumber as AndroidNumber
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.cobogos.brise.Brise
import org.cobogos.brise.PhoneTheme
import org.cobogos.brise.SystemBars
import org.cobogos.brise.Theme
import org.cobogos.phone.EmergencyNumber
import org.cobogos.phone.Help
import org.cobogos.phone.Tones
import org.cobogos.phone.offered
import org.cobogos.phone.ui.EmergencyAsks
import org.cobogos.phone.ui.EmergencyScreen

/** What Android reads of a call for help, and keeps out of what other apps can see. */
private const val MEANT = "android.telecom.extra.IS_USER_INTENT_EMERGENCY_CALL"
private const val SOURCE = "android.telecom.extra.CALL_SOURCE"
private const val FROM_KEYS = 1
private const val FROM_BLOCK = 2

/** The app that shows what the owner wrote for whoever helps. */
private const val INFORMATION = "android.telephony.action.EMERGENCY_ASSISTANCE"

/**
 * What Emergency opens: on the lock screen, in the menu of the power button, and in the setup. It works before the
 * first unlock after a restart, when people and calls cannot be read, so it reads neither.
 */
class EmergencyActivity : ComponentActivity(), EmergencyAsks {
    private val telephony by lazy { getSystemService(TelephonyManager::class.java) }
    private val tones by lazy { Tones(this) }
    private var offered by mutableStateOf(emptyList<EmergencyNumber>())

    /** The numbers are of the country the phone is in. Android says them when it is told, and again when they change. */
    private val numbers = object : TelephonyCallback(), TelephonyCallback.EmergencyNumberListListener {
        override fun onEmergencyNumberListChanged(all: Map<Int, List<AndroidNumber>>) { offered = all.read().offered() }
    }
    override val information: (() -> Unit)? by lazy { owner()?.let { intent -> { startActivity(intent) } } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        // Nothing of another app is drawn over what calls for help.
        window.setHideOverlayWindows(true)
        val asked = intent.data?.takeIf { it.scheme == "tel" }?.let { PhoneNumberUtils.stripSeparators(it.schemeSpecificPart) }.orEmpty()
        setContent {
            PhoneTheme {
                SystemBars(dark = Brise.tokens.theme == Theme.Light)
                EmergencyScreen(offered, this, asked)
            }
        }
    }

    /** Without a modem, or without leave to read them, there are no blocks, and the keys still call. */
    override fun onStart() {
        super.onStart()
        runCatching {
            offered = telephony.emergencyNumberList.read().offered()
            telephony.registerTelephonyCallback(mainExecutor, numbers)
        }
    }

    override fun onStop() {
        super.onStop()
        runCatching { telephony.unregisterTelephonyCallback(numbers) }
        tones.release()
    }

    /** Android takes a number that does not say who comes as one that calls all of them. Here it is not, so that it does not take the place of one that does. */
    private fun Map<Int, List<AndroidNumber>>.read(): List<EmergencyNumber> =
        (get(SubscriptionManager.getDefaultSubscriptionId()) ?: values.firstOrNull { it.isNotEmpty() }).orEmpty().map { one ->
            val comes = one.emergencyServiceCategories
            EmergencyNumber(one.number, buildSet {
                if (AndroidNumber.EMERGENCY_SERVICE_CATEGORY_POLICE in comes) add(Help.Police)
                if (AndroidNumber.EMERGENCY_SERVICE_CATEGORY_AMBULANCE in comes) add(Help.Ambulance)
                if (AndroidNumber.EMERGENCY_SERVICE_CATEGORY_FIRE_BRIGADE in comes) add(Help.Fire)
            })
        }

    override fun isEmergency(number: String): Boolean = runCatching { telephony.isEmergencyNumber(number) }.getOrDefault(false)

    override fun call(number: String, offered: Boolean) {
        val about = Bundle().apply {
            // Some numbers are also of something else, and this says which one is meant.
            putBoolean(MEANT, true)
            putInt(SOURCE, if (offered) FROM_BLOCK else FROM_KEYS)
        }
        getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", number, null), about)
    }

    override fun key(key: Char) = tones.play(key)

    /** Only an app of the system, since it opens over the lock screen. */
    private fun owner(): Intent? = packageManager
        .queryIntentActivities(Intent(INFORMATION), PackageManager.MATCH_SYSTEM_ONLY)
        .firstOrNull()?.activityInfo?.let { Intent(INFORMATION).setClassName(it.packageName, it.name) }
}
