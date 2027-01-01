package org.cobogos.phone

import android.app.role.RoleManager
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.cobogos.brise.Brise
import org.cobogos.brise.PhoneTheme
import org.cobogos.brise.SystemBars
import org.cobogos.brise.Theme
import org.cobogos.phone.call.Missed
import org.cobogos.phone.ui.Asks
import org.cobogos.phone.ui.KEYPAD
import org.cobogos.phone.ui.Known
import org.cobogos.phone.ui.PhoneScreen
import org.cobogos.phone.ui.RECENT

/** A code an app of the system listens to, such as the one that opens the tests of the phone. */
private val SECRET = Regex("""\*#\*#(\d+)#\*#\*""")
private const val KEY_LENGTH = 120
private const val KEY_VOLUME = 80
private const val DIALED = "dialed"

/** The id of someone Android has not given one to yet. */
private const val NOT_KEPT_YET = -1L

class PhoneActivity : ComponentActivity(), Asks {
    private val telecom by lazy { getSystemService(TelecomManager::class.java) }
    private val speller by lazy { numberSpeller() }
    private val role = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { look() }
    private var isPhoneApp by mutableStateOf(true)
    private var dialed by mutableStateOf("")

    /** The section another app asked for, until it is shown. */
    private var asked by mutableStateOf<Int?>(null)
    private var tones: ToneGenerator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        if (savedInstanceState == null) read(intent) else dialed = savedInstanceState.getString(DIALED).orEmpty()
        val first = asked ?: RECENT
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { look(); if (isPhoneApp) phone.book.follow() } }
        setContent {
            PhoneTheme {
                SystemBars(dark = Brise.tokens.theme == Theme.Light)
                val pages = rememberPagerState(first) { 3 }
                val people by phone.book.people.collectAsState()
                val recent by phone.book.recent.collectAsState()
                LaunchedEffect(asked) { asked?.let { pages.scrollToPage(it); asked = null } }
                LaunchedEffect(pages.settledPage, recent) { 
                    if (isPhoneApp && pages.settledPage == RECENT) {
                        telecom.cancelMissedCallsNotification()
                        withContext(Dispatchers.IO) { Missed.seen(this@PhoneActivity) }
                    }
                }
                PhoneScreen(Known(people, recent, isPhoneApp), this, pages, dialed, ::onDialed)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        read(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(DIALED, dialed)
    }

    override fun onStop() {
        super.onStop()
        tones?.release()
        tones = null
    }

    private fun look() { isPhoneApp = packageName == telecom.defaultDialerPackage }

    private fun read(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_DIAL, Intent.ACTION_VIEW -> if (intent.type == null) {
                intent.data?.takeIf { it.scheme == "tel" }?.let { dialed = PhoneNumberUtils.stripSeparators(it.schemeSpecificPart) }
                asked = KEYPAD
            } else {
                asked = RECENT
            }
            Intent.ACTION_CALL_BUTTON -> asked = RECENT
        }
    }

    private fun onDialed(number: String) {
        dialed = number
        val code = SECRET.matchEntire(number) ?: return
        dialed = ""
        getSystemService(TelephonyManager::class.java).sendDialerSpecialCode(code.groupValues[1])
    }

    override fun call(number: String) {
        telecom.placeCall(Uri.fromParts("tel", number, null), Bundle())
        dialed = ""
    }

    override fun voicemail() = telecom.placeCall(Uri.fromParts("voicemail", "", null), Bundle())

    override fun message(number: String) {
        runCatching { startActivity(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null))) }
    }

    override fun keep(person: Person?, draft: Draft) = change({ if (person == null) add(draft) else edit(person, draft) }) { people ->
        val numbers = draft.numbers.map(String::trim).filter(String::isNotEmpty)
        val now = person?.copy(name = draft.name.trim(), numbers = numbers) ?: Person(NOT_KEPT_YET, "", draft.name.trim(), numbers, false)
        if (person == null) people + now else people.map { if (it.id == person.id) now else it }
    }

    override fun favorite(person: Person, on: Boolean) = change({ favorite(person, on) }) { people -> people.map { if (it.id == person.id) it.copy(favorite = on) else it } }

    override fun delete(person: Person) = change({ delete(person) }) { people -> people.filter { it.id != person.id } }

    private fun change(work: Keeper.() -> Unit, seen: (List<Person>) -> List<Person>) {
        // It is finished even if the app is left meanwhile.
        phone.scope.launch { phone.book.keep(seen(phone.book.people.value.orEmpty()), work) }
    }

    override fun key(key: Char) {
        if (Settings.System.getInt(contentResolver, Settings.System.DTMF_TONE_WHEN_DIALING, 1) == 0) return
        if (getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        // A phone with too many sounds playing has none left for it, and says so with an exception.
        val player = tones ?: runCatching { ToneGenerator(AudioManager.STREAM_DTMF, KEY_VOLUME) }.getOrNull()?.also { tones = it } ?: return
        player.startTone(when (key) { '*' -> ToneGenerator.TONE_DTMF_S; '#' -> ToneGenerator.TONE_DTMF_P; else -> ToneGenerator.TONE_DTMF_0 + key.digitToInt() }, KEY_LENGTH)
    }

    override fun spell(number: String): String = speller(number)

    override fun becomePhoneApp() = role.launch(getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_DIALER))
}
