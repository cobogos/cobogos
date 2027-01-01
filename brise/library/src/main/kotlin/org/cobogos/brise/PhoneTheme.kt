package org.cobogos.brise

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

/**
 * The preferences the whole phone has, for an app other than Home, which keeps them. In the image they are
 * in the resources of Android, where Home puts them. On another Android, the theme is the phone's and the
 * rest is the factory's.
 */
fun Context.phonePreferences(): BrisePreferences {
    val factory = BrisePreferences()
    val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val fill = if (Build.VERSION.SDK_INT >= 34) getColor(android.R.color.system_primary_container_dark) else 0
    // Private to Android, so it is asked for by its name.
    val radius = resources.getIdentifier("config_buttonCornerRadius", "dimen", "android")
    val corner = if (radius == 0) null else resources.getDimension(radius) / resources.displayMetrics.density
    val scale = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    return preferencesOf(night != Configuration.UI_MODE_NIGHT_NO, fill, corner, scale == 0f) ?: factory.copy(
        theme = if (night == Configuration.UI_MODE_NIGHT_NO) Theme.Light else Theme.Dark,
        motion = if (scale == 0f) MotionLevel.Reduced else MotionLevel.Full,
    )
}

/** What the resources of Android say, or null when they are not the ones of Brise. */
internal fun preferencesOf(dark: Boolean, accentFill: Int, cornerRadius: Float?, still: Boolean): BrisePreferences? {
    val accent = Accent.entries.find { BrisePreferences(accent = it).resolve().colorAccentFill.toArgb() == accentFill } ?: return null
    val corner = CornerStyle.entries.find { BrisePreferences(corner = it).resolve().radiusControl == cornerRadius?.dp } ?: CornerStyle.Modern
    return BrisePreferences(if (dark) Theme.Dark else Theme.Light, corner, accent, motion = if (still) MotionLevel.Reduced else MotionLevel.Full)
}

/** Brise with the preferences of the phone. */
@Composable
fun PhoneTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    // Android changes the configuration when the user changes any of them.
    val preferences = remember(context, LocalConfiguration.current) { context.phonePreferences() }
    BriseTheme(preferences, content)
}

/** Whether the icons of the status and navigation bars are dark, for what is drawn behind them. */
@Composable
fun SystemBars(dark: Boolean) {
    val view = LocalView.current
    val window = (view.context as? android.app.Activity)?.window ?: return
    SideEffect {
        val both = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        window.insetsController?.setSystemBarsAppearance(if (dark) both else 0, both)
    }
}
