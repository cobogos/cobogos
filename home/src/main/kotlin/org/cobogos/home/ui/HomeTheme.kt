package org.cobogos.home.ui

import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.Theme
import org.cobogos.home.HomeApplication

/** Brise with the preferences of the user, and system bars that go with them. */
@Composable
fun HomeTheme(content: @Composable () -> Unit) {
    val home = LocalContext.current.applicationContext as HomeApplication
    val preferences by home.preferences.preferences.collectAsState()
    val activity = LocalActivity.current
    BriseTheme(preferences) {
        val tokens = Brise.tokens
        LaunchedEffect(tokens.theme) {
            val window = activity?.window ?: return@LaunchedEffect
            window.behindTheBars(tokens.colorNeutralBlack.copy(alpha = 0f).toArgb())
            WindowCompat.getInsetsController(window, window.decorView).run {
                isAppearanceLightStatusBars = tokens.theme == Theme.Light
                isAppearanceLightNavigationBars = tokens.theme == Theme.Light
            }
        }
        content()
    }
}

/**
 * Draws behind the system bars. Not with enableEdgeToEdge: it colors the bars again each time the phone changes
 * its theme, over the color Home chose for the wallpaper.
 */
@Suppress("DEPRECATION") // The colors are for Android 12 to 14. From 15 on, the bars are always clear.
private fun Window.behindTheBars(clear: Int) {
    WindowCompat.setDecorFitsSystemWindows(this, false)
    statusBarColor = clear
    navigationBarColor = clear
    isStatusBarContrastEnforced = false
    isNavigationBarContrastEnforced = false
    attributes = attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
}
