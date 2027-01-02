package org.cobogos.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.cobogos.brise.Brise
import org.cobogos.brise.PhoneTheme
import org.cobogos.brise.SystemBars
import org.cobogos.brise.Theme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        setContent {
            PhoneTheme {
                SystemBars(dark = Brise.tokens.theme == Theme.Light)
                SettingsScreen(::open)
            }
        }
    }

    private fun open(screen: Screen) = try {
        startActivity(screen.intent())
    } catch (error: ActivityNotFoundException) {
        Log.w("Settings", "nothing opens $screen", error)
    } catch (error: SecurityException) {
        Log.w("Settings", "not allowed to open $screen", error)
    }
}

internal fun Screen.intent(): Intent = when (this) {
    is Screen.Lineage -> Intent(action).setPackage(app)
    is Screen.LineageClass -> Intent().setClassName("com.android.settings", name)
    is Screen.Brise -> Intent(action).setPackage(app)
}
