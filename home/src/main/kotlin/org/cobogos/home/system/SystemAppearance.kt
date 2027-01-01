package org.cobogos.home.system

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.content.om.IOverlayManager
import android.os.Process
import android.os.RemoteException
import android.os.ServiceManager
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.cobogos.brise.Accent
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.CornerStyle
import org.cobogos.brise.Theme
import org.cobogos.home.PreferenceStore
import org.cobogos.brise.resolve
import kotlin.math.roundToInt

/** What Home can change in the look of the whole phone. */
interface Platform {
    fun setDark(dark: Boolean)

    /** Turns the resource overlay of a package on or off. Doing it again changes nothing. */
    fun setOverlay(name: String, on: Boolean)

    /** How opaque the background of the Action Center is, from 0 to 100. */
    fun setActionCenterOpacity(percent: Int)
}

private data class Look(val dark: Boolean, val overlays: Set<String>)

/** The parts of Android whose corners follow the Corner Style. Their colors come from the framework. */
private val cornerApps = listOf("framework", "systemui", "settings", "keyboard", "permissions", "setup")

private fun overlaysOf(accent: Accent, corner: CornerStyle): Set<String> = buildSet {
    val factory = BrisePreferences()
    if (accent != factory.accent) add("org.cobogos.overlay.framework.accent_${accent.name.lowercase()}")
    if (corner != factory.corner) cornerApps.forEach { add("org.cobogos.overlay.$it.corner_${corner.name.lowercase()}") }
}

/** Every overlay there is. The factory choice of a preference has none (ADR-0011). */
val everyOverlay: Set<String> = Accent.entries.flatMap { accent -> CornerStyle.entries.flatMap { overlaysOf(accent, it) } }.toSet()

private fun BrisePreferences.look() = Look(theme == Theme.Dark, overlaysOf(accent, corner))

/** Makes the whole phone follow the preferences, from now on. */
suspend fun Platform.follow(preferences: Flow<BrisePreferences>) = preferences.map { it.look() }.distinctUntilChanged().collect { look ->
    setDark(look.dark)
    // The new one goes on before the old one goes off, so the factory look never shows between them.
    everyOverlay.sortedBy { it !in look.overlays }.forEach { name ->
        try {
            setOverlay(name, name in look.overlays)
        } catch (error: SecurityException) {
            // One part of Android keeps its look. It must not take the home screen down with it.
            Log.w("Appearance", "Android refused the overlay $name", error)
        } catch (error: IllegalArgumentException) {
            // A Home newer than the image, which does not have this one yet.
            Log.w("Appearance", "the image has no overlay $name", error)
        }
    }
}

/** Whether the phone is dark. A mode that follows the hour says nothing by itself, so there it is what the screen shows. */
fun isDark(nightMode: Int, uiMode: Int) = when (nightMode) {
    UiModeManager.MODE_NIGHT_YES -> true
    UiModeManager.MODE_NIGHT_NO -> false
    else -> uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
}

fun Context.isDark() = isDark(getSystemService(UiModeManager::class.java).nightMode, resources.configuration.uiMode)

/** Takes the theme chosen outside Home, in the setup wizard, in Settings, or in the Action Center, from now on. */
suspend fun PreferenceStore.followTheme(phoneIsDark: Flow<Boolean>) = phoneIsDark.collect(::takeTheme)

fun PreferenceStore.takeTheme(dark: Boolean) = change { it.copy(theme = if (dark) Theme.Dark else Theme.Light) }

/** Makes the Action Center follow its opacity, from now on. It is apart because a slider changes it many times a second. */
suspend fun Platform.followOpacity(preferences: Flow<BrisePreferences>) = preferences.map { preference ->
    val tokens = preference.resolve()
    ((preference.actionCenterOpacity ?: tokens.actionCenterOpacity).coerceIn(tokens.actionCenterOpacityLeast, 1f) * 100).roundToInt()
}.distinctUntilChanged().collect(::setActionCenterOpacity)

/** It needs CHANGE_OVERLAY_PACKAGES and WRITE_SECURE_SETTINGS, which only the system image gives. */
class AndroidPlatform(private val context: Context) : Platform {
    private val overlays by lazy { IOverlayManager.Stub.asInterface(ServiceManager.getService("overlay")) }

    override fun setDark(dark: Boolean) {
        val modes = context.getSystemService(UiModeManager::class.java)
        // A theme that follows the hour stays so until the user chooses the other one.
        if (context.isDark() != dark) modes.nightMode = if (dark) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
    }

    override fun setOverlay(name: String, on: Boolean) {
        try {
            if (!overlays.setEnabled(name, on, Process.myUid() / UIDS_PER_USER)) Log.w("Appearance", "the image has no overlay $name")
        } catch (error: RemoteException) {
            Log.w("Appearance", "the overlay $name did not change", error)
        }
    }

    override fun setActionCenterOpacity(percent: Int) {
        // SystemUI reads it by this name, in ActionCenterTransparency.
        Settings.Secure.putInt(context.contentResolver, "cobogos_action_center_opacity", percent)
    }

    private companion object {
        const val UIDS_PER_USER = 100_000
    }
}
