package org.cobogos.home.ui

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.Theme
import org.cobogos.home.HomeApplication

/** Brise with the preferences of the user, and system bars that go with them. */
@Composable
fun HomeTheme(content: @Composable () -> Unit) {
    val home = LocalContext.current.applicationContext as HomeApplication
    val preferences by home.preferences.preferences.collectAsState()
    val activity = LocalActivity.current as? ComponentActivity
    BriseTheme(preferences) {
        val tokens = Brise.tokens
        LaunchedEffect(tokens.theme) {
            val clear = tokens.colorNeutralBlack.copy(alpha = 0f).toArgb()
            val style = if (tokens.theme == Theme.Dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
            activity?.enableEdgeToEdge(style, style)
            activity?.window?.isNavigationBarContrastEnforced = false
        }
        content()
    }
}
