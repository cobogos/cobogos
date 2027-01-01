package org.cobogos.home

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.cobogos.brise.Accent
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.CornerStyle
import org.cobogos.brise.GridDensity
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Theme
import org.cobogos.brise.WallpaperPlace
import org.cobogos.home.grid.TileGridState

/** Where the choices of the user are kept. As an ordinary app they are Home's own; in the image they are the system's. */
interface PreferenceStore {
    val preferences: StateFlow<BrisePreferences>
    fun change(change: (BrisePreferences) -> BrisePreferences)
}

private inline fun <reified T : Enum<T>> SharedPreferences.choice(key: String, factory: T): T = enumValues<T>().find { it.name == getString(key, null) } ?: factory

private fun SharedPreferences.number(key: String): Float? = if (contains(key)) getFloat(key, 0f) else null

private fun SharedPreferences.Editor.putNumber(key: String, value: Float?) {
    if (value == null) remove(key) else putFloat(key, value)
}

class LocalPreferences(private val saved: SharedPreferences) : PreferenceStore {
    private val current = MutableStateFlow(read())
    override val preferences = current.asStateFlow()

    private fun read(): BrisePreferences {
        val factory = BrisePreferences()
        return BrisePreferences(
            saved.choice<Theme>("theme", factory.theme),
            saved.choice<CornerStyle>("corner", factory.corner),
            saved.choice<Accent>("accent", factory.accent),
            saved.choice<GridDensity>("density", factory.density),
            saved.choice<MotionLevel>("motion", factory.motion),
            saved.number("tileOpacity"),
            saved.number("actionCenterOpacity"),
            saved.choice<WallpaperPlace>("wallpaperPlace", factory.wallpaperPlace),
            saved.number("tileOpacityInside"),
        )
    }

    @Synchronized
    override fun change(change: (BrisePreferences) -> BrisePreferences) {
        val next = change(current.value)
        saved.edit {
            putString("theme", next.theme.name)
            putString("corner", next.corner.name)
            putString("accent", next.accent.name)
            putString("density", next.density.name)
            putString("motion", next.motion.name)
            putNumber("tileOpacity", next.tileOpacity)
            putNumber("actionCenterOpacity", next.actionCenterOpacity)
            putString("wallpaperPlace", next.wallpaperPlace.name)
            putNumber("tileOpacityInside", next.tileOpacityInside)
        }
        current.value = next
    }
}

/** Where the arrangement of the Tile Grid is kept. */
class GridStore(private val saved: SharedPreferences) {
    fun load(): TileGridState? = TileGridState.fromJson(saved.getString("grid", null))
    fun save(grid: TileGridState) = saved.edit { putString("grid", grid.toJson()) }
}
