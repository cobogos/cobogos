package org.cobogos.home

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.Theme
import org.cobogos.brise.resolve
import org.cobogos.home.apps.Person
import org.cobogos.home.apps.SettingEntry
import org.cobogos.home.grid.PinnedTile
import org.cobogos.home.grid.TileId
import org.cobogos.home.ui.HomeActions
import org.cobogos.home.ui.HomeScreen
import org.cobogos.home.ui.HomeUi
import org.cobogos.home.ui.TILE_GRID
import org.cobogos.home.ui.TileMotion
import org.cobogos.home.ui.rememberHomeUi

class HomeActivity : ComponentActivity(), HomeActions {
    private val home get() = application as HomeApplication
    private val model get() = home.model
    private var ui: HomeUi? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val preferences by home.preferences.preferences.collectAsState()
            val state by model.state.collectAsState()
            BriseTheme(preferences) {
                val tokens = Brise.tokens
                LaunchedEffect(tokens.theme) {
                    val clear = tokens.colorNeutralBlack.copy(alpha = 0f).toArgb()
                    val style = if (tokens.theme == Theme.Dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
                    enableEdgeToEdge(style, style)
                    window.isNavigationBarContrastEnforced = false
                }
                val ui = rememberHomeUi().also { ui = it }
                LaunchedEffect(ui) { snapshotFlow { ui.query.text.toString() }.collect(model::search) }
                HomeScreen(state, this, ui, Modifier.navigationBarsPadding().imePadding(), preferences.copy(tileOpacity = null).resolve().tileOpacity)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        ui?.let { if (it.motion.phase == TileMotion.Phase.Gone) it.returned = true }
    }

    /** Home was asked for while it is already on screen: it goes back to the Tile Grid. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val ui = ui ?: return
        ui.letGo()
        val tokens = home.preferences.preferences.value.resolve()
        lifecycleScope.launch { ui.goTo(TILE_GRID, tokens) }
    }

    override fun open(id: TileId, from: Rect?) {
        // The Tiles carry the motion, so the app comes without one of its own.
        val options = ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle()
        val offered = model.offerOf(id)
        val opened = if (offered != null) start(Intent(offered).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), options) else home.apps.open(id, options)
        if (opened) model.opened(id.copy(tile = null)) else ui?.motion?.settle()
    }

    override fun openPerson(person: Person) { start(Intent(Intent.ACTION_VIEW, Uri.parse(person.uri))) }
    override fun openSetting(setting: SettingEntry) { start(Intent(setting.action)) }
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
    override fun move(id: TileId, onto: TileId) = model.move(id, onto)
    override fun resize(id: TileId) = model.resize(id)
    override fun change(id: TileId, change: (PinnedTile) -> PinnedTile) = model.change(id, change)
}
