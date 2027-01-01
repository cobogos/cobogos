package org.cobogos.home

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Rect
import androidx.core.view.WindowCompat
import org.cobogos.brise.Brise
import org.cobogos.brise.Theme
import org.cobogos.brise.WallpaperPlace
import org.cobogos.brise.resolve
import org.cobogos.home.apps.Person
import org.cobogos.home.apps.SettingEntry
import org.cobogos.home.apps.webSearch
import org.cobogos.home.grid.PinnedTile
import org.cobogos.home.grid.TileId
import org.cobogos.home.system.darkMarksOnWallpaper
import org.cobogos.home.ui.HomeActions
import org.cobogos.home.ui.HomeScreen
import org.cobogos.home.ui.HomeTheme
import org.cobogos.home.ui.HomeUi
import org.cobogos.home.ui.TILE_GRID
import org.cobogos.home.ui.TileMotion
import org.cobogos.home.ui.darkOnWallpaper
import org.cobogos.home.ui.rememberHomeUi
import org.cobogos.home.ui.wallpaperScrim

class HomeActivity : ComponentActivity(), HomeActions {
    private val home get() = application as HomeApplication
    private val model get() = home.model
    private var ui: HomeUi? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val preferences by home.preferences.preferences.collectAsState()
            val state by model.state.collectAsState()
            HomeTheme {
                val ui = rememberHomeUi().also { ui = it }
                LaunchedEffect(ui) { snapshotFlow { ui.query.text.toString() }.collect(model::search) }
                val factoryOpacity = preferences.copy(tileOpacity = null, wallpaperPlace = WallpaperPlace.Behind).resolve().tileOpacity
                val tokens = Brise.tokens
                val inside = preferences.wallpaperPlace == WallpaperPlace.Inside
                val darkMarks by remember { darkMarksOnWallpaper() }.collectAsState(null)
                // Only the Tile Grid shows the wallpaper as it is; the other pages have a surface of the theme.
                val dark = if (ui.pages.targetPage == TILE_GRID) !ui.tilesUnderStatusBar && darkOnWallpaper(tokens, wallpaperScrim(tokens, factoryOpacity), darkMarks?.top.takeUnless { inside }) else tokens.theme == Theme.Light
                LaunchedEffect(dark, tokens.theme) { WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = dark }
                HomeScreen(state, this@HomeActivity, ui, factoryOpacity = factoryOpacity, darkMarks = darkMarks?.bottom, inside = inside)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        isOnScreen = false
    }

    override fun onStart() {
        super.onStart()
        isOnScreen = true
        ui?.let { if (it.motion.phase == TileMotion.Phase.Gone) it.returned = true }
    }

    /** Home was asked for while it is already on screen: it goes back to the Tile Grid. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        ui?.comeHome()
    }

    override fun open(id: TileId, from: Rect?) {
        // The Tiles leave by themselves. In the image Android then turns the app in, by the same Turnstile;
        // elsewhere its motion would be another, so the app comes without one.
        val options = if (home.inImage) null else ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle()
        val offered = model.offerOf(id)
        val opened = if (offered != null) start(Intent(offered).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), options) else home.apps.open(id, options)
        if (opened) model.opened(id.copy(tile = null)) else ui?.motion?.settle()
    }

    override fun openPerson(person: Person) { start(Intent(Intent.ACTION_VIEW, Uri.parse(person.uri))) }
    override fun openSetting(setting: SettingEntry) { start(Intent(setting.action)) }
    override fun searchWeb(text: String) { start(Intent(Intent.ACTION_VIEW, webSearch(text))) }
    override fun openWallpaper() { start(Intent(Intent.ACTION_SET_WALLPAPER)) }

    private fun start(intent: Intent, options: Bundle? = null): Boolean = try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), options)
        true
    } catch (error: ActivityNotFoundException) {
        Log.w("Home", "nothing opens it", error)
        false
    } catch (error: SecurityException) {
        Log.w("Home", "not allowed to open it", error)
        false
    }

    override fun pin(id: TileId) = model.pin(id)
    override fun unpin(id: TileId) = model.unpin(id)
    override fun showInfo(id: TileId) { home.apps.showInfo(id) }
    override fun uninstall(id: TileId) { home.apps.removal(id)?.let { start(it) } }
    override fun move(id: TileId, onto: TileId) = model.move(id, onto)
    override fun resize(id: TileId) = model.resize(id)
    override fun change(id: TileId, change: (PinnedTile) -> PinnedTile) = model.change(id, change)

    companion object {
        /** Multitasking opens on another card when it is not opened from an app. */
        var isOnScreen = false
            private set
    }
}
