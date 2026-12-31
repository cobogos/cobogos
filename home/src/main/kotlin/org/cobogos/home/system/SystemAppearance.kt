package org.cobogos.home.system

import android.app.UiModeManager
import android.content.Context
import android.content.om.IOverlayManager
import android.os.Process
import android.os.RemoteException
import android.os.ServiceManager
import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.cobogos.brise.Accent
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.CornerStyle
import org.cobogos.brise.Theme

/** What Home can change in the look of the whole phone. */
interface Platform {
    fun setDark(dark: Boolean)

    /** Turns the resource overlay of a package on or off. Doing it again changes nothing. */
    fun setOverlay(name: String, on: Boolean)
}

private data class Look(val dark: Boolean, val overlays: Set<String>)

private const val OVERLAY = "org.cobogos.overlay.framework"

/** Every overlay there is. The factory choice of a preference has none (ADR-0011). */
private val everyOverlay = Accent.entries.map { "$OVERLAY.accent_${it.name.lowercase()}" to (it == BrisePreferences().accent) }
    .plus(CornerStyle.entries.map { "$OVERLAY.corner_${it.name.lowercase()}" to (it == BrisePreferences().corner) })
    .filterNot { (_, factory) -> factory }.map { (name, _) -> name }

private fun BrisePreferences.look() = Look(
    theme == Theme.Dark,
    everyOverlay.intersect(setOf("$OVERLAY.accent_${accent.name.lowercase()}", "$OVERLAY.corner_${corner.name.lowercase()}")),
)

/** Makes the whole phone follow the preferences, from now on. */
suspend fun Platform.follow(preferences: Flow<BrisePreferences>) = preferences.map { it.look() }.distinctUntilChanged().collect { look ->
    setDark(look.dark)
    // The new one goes on before the old one goes off, so the factory look never shows between them.
    everyOverlay.sortedBy { it !in look.overlays }.forEach { setOverlay(it, it in look.overlays) }
}

/** It needs CHANGE_OVERLAY_PACKAGES, which only the system image gives. */
class AndroidPlatform(private val context: Context) : Platform {
    private val overlays by lazy { IOverlayManager.Stub.asInterface(ServiceManager.getService("overlay")) }

    override fun setDark(dark: Boolean) {
        val modes = context.getSystemService(UiModeManager::class.java)
        val wanted = if (dark) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
        if (modes.nightMode != wanted) modes.nightMode = wanted
    }

    override fun setOverlay(name: String, on: Boolean) {
        try {
            if (!overlays.setEnabled(name, on, Process.myUid() / UIDS_PER_USER)) Log.w("Appearance", "the image has no overlay $name")
        } catch (error: RemoteException) {
            Log.w("Appearance", "the overlay $name did not change", error)
        }
    }

    private companion object {
        const val UIDS_PER_USER = 100_000
    }
}
