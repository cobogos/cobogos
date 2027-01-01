package org.cobogos.clock

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.cobogos.brise.Brise
import org.cobogos.brise.PhoneTheme
import org.cobogos.brise.SystemBars
import org.cobogos.brise.Theme
import org.cobogos.clock.ui.ALARMS
import org.cobogos.clock.ui.ClockScreen

class ClockActivity : ComponentActivity() {
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** The section another app asked for, until it is shown. */
    private var asked by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        val first = intent.section()
        setContent {
            PhoneTheme {
                SystemBars(dark = Brise.tokens.theme == Theme.Light)
                val pages = rememberPagerState(first ?: ALARMS) { 4 }
                LaunchedEffect(asked) { asked?.let { pages.scrollToPage(it); asked = null } }
                ClockScreen(clock, PhoneTime, pages, ::askToSound)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        asked = intent.section()
    }

    /** In the image it is given. Elsewhere, an alarm cannot show itself without it. */
    private fun askToSound() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {
        private const val SECTION = "section"
        private fun Intent.section(): Int? = if (hasExtra(SECTION)) getIntExtra(SECTION, ALARMS).coerceIn(0, 3) else null
        fun intent(context: Context, section: Int): Intent = Intent(context, ClockActivity::class.java).putExtra(SECTION, section)
    }
}
