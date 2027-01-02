package org.cobogos.home.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.cobogos.brise.Accent
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.BriseTokens
import org.cobogos.brise.Command
import org.cobogos.brise.CommandBar
import org.cobogos.brise.ICON_WEIGHT_ON_TILE
import org.cobogos.brise.Icon
import org.cobogos.brise.IconButton
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Theme
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pageTop
import org.cobogos.brise.pressable
import org.cobogos.brise.shapeControl
import org.cobogos.home.R
import org.cobogos.home.system.DarkMarks
import org.cobogos.home.apps.App
import org.cobogos.home.apps.Letter
import org.cobogos.home.apps.Person
import org.cobogos.home.apps.SearchResults
import org.cobogos.home.apps.SettingEntry
import org.cobogos.home.grid.Cell
import org.cobogos.home.grid.PinnedTile
import org.cobogos.home.grid.Spot
import org.cobogos.home.grid.TileId

const val SHELF = 0
const val TILE_GRID = 1
const val APP_LIST = 2

/** What Home asks of whoever holds its state. */
interface HomeActions {
    /** Opens an app. [from] is where its Tile is on the screen, when it was opened from one. */
    fun open(id: TileId, from: Rect? = null)
    fun openPerson(person: Person)
    fun openSetting(setting: SettingEntry)
    fun searchWeb(text: String)
    fun openWallpaper()
    fun pin(id: TileId)
    fun unpin(id: TileId)
    fun showInfo(id: TileId)
    fun uninstall(id: TileId)
    /** A Tile was dropped: where every Tile on the grid is now. */
    fun place(spots: Map<TileId, Spot>)
    fun resize(id: TileId)
    fun change(id: TileId, change: (PinnedTile) -> PinnedTile)
}

/** What Home shows. */
data class HomeState(
    val tiles: List<TileModel> = emptyList(),
    val letters: List<Letter> = emptyList(),
    val recent: List<App> = emptyList(),
    val results: SearchResults = SearchResults(),
)

/** What only the screen knows: where the user is in it. */
@Stable
class HomeUi(val pages: PagerState, val query: TextFieldState = TextFieldState()) {
    val arrangement = ArrangementState()
    val motion = TileMotion()
    val searchFocus = FocusRequester()
    var heldApp by mutableStateOf<TileId?>(null)
    var strip by mutableStateOf<Strip?>(null)

    /** Set when Home is on screen again after an app was opened from a Tile. */
    internal var returned by mutableStateOf(false)

    /** How often Home was asked for while it was already on screen. */
    internal var asked by mutableIntStateOf(0)
        private set

    /** Back to the Tile Grid, with nothing held. It can be called from outside the composition. */
    fun comeHome() {
        letGo()
        comeBack()
        asked++
    }

    /** Home is in front again: Tiles that left for an app arrive, once the last is gone. */
    fun comeBack() {
        if (motion.phase == TileMotion.Phase.Gone || motion.phase == TileMotion.Phase.Leaving) returned = true
    }

    fun letGo() {
        arrangement.leave()
        heldApp = null
        strip = null
    }

    /** The Tiles went up behind the status bar, which then has to be read over them, as their own text is. */
    var tilesUnderStatusBar by mutableStateOf(false)
        internal set

    val isHolding get() = arrangement.active || heldApp != null

    suspend fun goTo(page: Int, tokens: BriseTokens) {
        if (tokens.motion == MotionLevel.Reduced) pages.scrollToPage(page) else pages.animateScrollToPage(page)
    }
}

enum class Strip { Color, Icon }

@Composable
fun rememberHomeUi(): HomeUi {
    // Not saved: Home always starts on the Tile Grid.
    return remember { HomeUi(PagerState(TILE_GRID) { 3 }) }
}

/** How dark the wallpaper behind the Tiles gets, so that a see-through Tile stays legible (docs/brise/tile-grid.md). */
fun wallpaperScrim(tokens: BriseTokens, factoryOpacity: Float): Float {
    val share = (factoryOpacity - tokens.tileOpacity) / (factoryOpacity - tokens.tileScrimFullAt)
    return tokens.tileScrim * share.coerceIn(0f, 1f)
}

/** What is drawn straight on the wallpaper takes the color the wallpaper asks for, and the theme's when that is not known. */
fun darkOnWallpaper(tokens: BriseTokens, scrim: Float, darkMarks: Boolean?): Boolean = when {
    darkMarks == null -> tokens.theme == Theme.Light
    else -> darkMarks && scrim == 0f
}

/** Which bars of the phone need dark icons, for what Home draws behind each. */
data class DarkBars(val status: Boolean, val navigation: Boolean)

/** Only the Tile Grid shows the wallpaper as it is. The other pages, and the bar of what is held, have a surface of the theme. */
fun HomeUi.darkBars(tokens: BriseTokens, scrim: Float, darkMarks: DarkMarks?, inside: Boolean): DarkBars {
    val light = tokens.theme == Theme.Light
    if (pages.targetPage != TILE_GRID) return DarkBars(light, light)
    return DarkBars(
        status = !tilesUnderStatusBar && darkOnWallpaper(tokens, scrim, darkMarks?.top.takeUnless { inside }),
        navigation = if (isHolding) light else darkOnWallpaper(tokens, scrim, darkMarks?.bottom.takeUnless { inside }),
    )
}

/** The three pages of Home, over the wallpaper. With the wallpaper [inside] the Tiles, each Tile is a window onto it and nothing else shows it. */
@Composable
fun HomeScreen(state: HomeState, actions: HomeActions, ui: HomeUi = rememberHomeUi(), modifier: Modifier = Modifier, factoryOpacity: Float = 0.85f, darkMarks: Boolean? = null, inside: Boolean = false) {
    val tokens = Brise.tokens
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    fun goTo(page: Int) = scope.launch { ui.goTo(page, tokens) }

    // Changing page lets go of whatever is held, and closes the keyboard.
    LaunchedEffect(ui) {
        snapshotFlow { ui.pages.currentPage }.drop(1).collect { page ->
            ui.letGo()
            if (page != SHELF) {
                focus.clearFocus()
                ui.query.edit { replace(0, length, "") }
            }
        }
    }
    LaunchedEffect(ui.asked) { if (ui.asked > 0) ui.goTo(TILE_GRID, tokens) }
    // Back never leaves Home: it lets go, or returns to the Tile Grid.
    BackHandler { if (ui.isHolding) ui.letGo() else if (ui.pages.currentPage != TILE_GRID) goTo(TILE_GRID) }

    Column(modifier.fillMaxSize()) {
        HorizontalPager(ui.pages, Modifier.weight(1f), beyondViewportPageCount = 1, userScrollEnabled = ui.arrangement.dragged == null) { page ->
            when (page) {
                SHELF -> Shelf(ui.query, state.results, state.recent, { actions.open(it.id) }, actions::openPerson, actions::openSetting, actions::searchWeb, Modifier.pageSurface(tokens, inside), focus = ui.searchFocus)
                TILE_GRID -> GridPage(state, actions, ui, wallpaperScrim(tokens, factoryOpacity), darkMarks, inside, { scope.launch { ui.goTo(SHELF, tokens); ui.searchFocus.requestFocus() } }, ::goTo)
                APP_LIST -> AppList(state.letters, ui.heldApp, { actions.open(it.id) }, { ui.heldApp = it?.id }, Modifier.pageSurface(tokens, inside), bottom = if (ui.isHolding) 0.dp else pageBottom())
            }
        }
        // The bar is the last thing on the screen, so its surface goes on behind the navigation bar.
        Column(Modifier.background(tokens.colorSurface)) {
            HeldCommands(state, actions, ui)
            if (ui.isHolding) Spacer(Modifier.height(pageBottom()))
        }
    }
}

/** What the pages beside the Tile Grid are drawn on. The wallpaper is seen through it, unless only the Tiles show it. */
private fun Modifier.pageSurface(tokens: BriseTokens, inside: Boolean) = background(tokens.colorBackground.copy(alpha = if (inside) 1f else tokens.surfaceScrim))

@Composable
private fun GridPage(state: HomeState, actions: HomeActions, ui: HomeUi, scrim: Float, darkMarks: Boolean?, inside: Boolean, onSearch: () -> Unit, goTo: (Int) -> Unit) {
    val tokens = Brise.tokens
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    // With another app, another page, or nothing on the screen, no Tile turns over and no time is counted.
    val lifecycle = LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val inSight = remember(ui, lifecycle) { { lifecycle.value.isAtLeast(Lifecycle.State.STARTED) && ui.pages.targetPage == TILE_GRID } }
    var page by remember { mutableStateOf(IntSize.Zero) }
    var places by remember { mutableStateOf(emptyMap<TileId, Cell>()) }
    LaunchedEffect(ui, scroll) { snapshotFlow { scroll.value > 0 }.collect { ui.tilesUnderStatusBar = it } }
    BoxWithConstraints(Modifier.fillMaxSize().onSizeChanged { page = it }.background(if (inside) tokens.colorBackground else tokens.colorNeutralBlack.copy(alpha = scrim))) {
        val viewport = constraints.maxHeight
        Column(
            Modifier
                // The page ends above the navigation buttons, so that nothing passes under them.
                .padding(bottom = if (ui.isHolding) 0.dp else pageBottom())
                // Android stretches a page past its end in a layer of its own, where a Tile no longer cuts through to the wallpaper.
                .verticalScroll(scroll, overscrollEffect = if (inside) null else rememberOverscrollEffect())
                .heightIn(min = maxHeight - if (ui.isHolding) 0.dp else pageBottom())
                .pointerInput(ui) { detectTapGestures { ui.letGo() } }
                .padding(start = tokens.space3, top = pageTop(), end = tokens.space3),
        ) {
            CompositionLocalProvider(LocalTileWindow provides scrim.takeIf { inside }, LocalTilesLive provides inSight) {
                TileGrid(
                    state.tiles,
                    ui.arrangement,
                    ui.motion,
                    scroll,
                    onOpen = { id, rect ->
                        scope.launch {
                            ui.returned = false
                            ui.motion.leave(visible(places, scroll.value, page.height, page.width), id, tokens) { actions.open(id, rect) }
                        }
                    },
                    onPlace = actions::place,
                    onUnpin = { actions.unpin(it); ui.letGo() },
                    onResize = actions::resize,
                    onLetGo = ui::letGo,
                    viewport = viewport,
                    above = pageTop(),
                    onPlaced = { places = it },
                )
            }
            Spacer(Modifier.weight(1f))
            // They come after the last Tile, and rest at the bottom when the Tiles do not fill the page.
            if (!ui.isHolding) {
                val color = when {
                    inside -> tokens.colorTextSecondary
                    darkMarks != null -> if (darkOnWallpaper(tokens, scrim, darkMarks)) tokens.colorNeutralInk else tokens.colorNeutralOffWhite
                    scrim > 0f -> tokens.colorTextPrimary
                    else -> tokens.colorTextSecondary
                }
                Row(Modifier.fillMaxWidth().padding(top = tokens.space4, bottom = tokens.space2), Arrangement.SpaceBetween) {
                    IconButton(BriseIcons.Search, stringResource(R.string.search), { onSearch() }, color = color)
                    IconButton(BriseIcons.Right, stringResource(R.string.all_apps), { goTo(APP_LIST) }, color = color)
                }
            } else {
                Spacer(Modifier.size(tokens.space8))
            }
        }
    }
    // Coming back to Home, the Tiles arrive. The effect is not keyed by what it changes, or it would cancel itself.
    val current by rememberUpdatedState(tokens)
    LaunchedEffect(ui) {
        snapshotFlow { ui.returned && ui.motion.phase == TileMotion.Phase.Gone && places.isNotEmpty() }.filter { it }.collect {
            ui.returned = false
            ui.motion.arrive(visible(places, scroll.value, page.height, page.width), current)
        }
    }
}

/** The Tiles on screen: only they take part in the arrival, so a long grid does not lengthen it. */
internal fun visible(places: Map<TileId, Cell>, scrolled: Int, viewport: Int, width: Int): Map<TileId, Cell> {
    val unit = width.toFloat() / (places.values.maxOfOrNull { it.right } ?: return places)
    return places.filterValues { it.bottom * unit > scrolled && it.row * unit < scrolled + viewport }
}

/** The Command Bar is only there while something is held. */
@Composable
private fun HeldCommands(state: HomeState, actions: HomeActions, ui: HomeUi) {
    val heldTile = state.tiles.find { it.pinned.id == ui.arrangement.held }?.pinned
    val heldApp = ui.heldApp
    if (heldTile != null) {
        ui.strip?.let { strip -> ChoiceStrip(strip, heldTile) { change -> actions.change(heldTile.id, change) } }
        CommandBar(listOf(
            Command(BriseIcons.Personal, stringResource(R.string.command_color)) { ui.strip = if (ui.strip == Strip.Color) null else Strip.Color },
            Command(BriseIcons.Icon, stringResource(R.string.command_icon)) { ui.strip = if (ui.strip == Strip.Icon) null else Strip.Icon },
            Command(BriseIcons.Bolt, stringResource(if (heldTile.static) R.string.command_live else R.string.command_static)) { actions.change(heldTile.id) { it.copy(static = !it.static) } },
            Command(BriseIcons.Eyeoff, stringResource(if (heldTile.hidesContent) R.string.command_show else R.string.command_hide)) { actions.change(heldTile.id) { it.copy(hidesContent = !it.hidesContent) } },
        ))
    } else if (heldApp != null) {
        val pinned = state.tiles.any { it.pinned.id == heldApp }
        val removable = state.letters.any { letter -> letter.apps.any { it.id == heldApp && it.removable } }
        CommandBar(listOfNotNull(
            Command(if (pinned) BriseIcons.Unpin else BriseIcons.Pin, stringResource(if (pinned) R.string.unpin_from_grid else R.string.pin)) {
                if (pinned) actions.unpin(heldApp) else actions.pin(heldApp)
                ui.letGo()
            },
            Command(BriseIcons.About, stringResource(R.string.app_info)) {
                actions.showInfo(heldApp)
                ui.letGo()
            },
            if (!removable) null else Command(BriseIcons.Trash, stringResource(R.string.uninstall)) {
                actions.uninstall(heldApp)
                ui.letGo()
            },
        ))
    }
}

/** The icons a user can give a Tile. System symbols that would mislead, such as Wi-Fi, are not among them. */
private val TILE_ICONS = with(BriseIcons) { listOf(Message, Note, Music, Calendar, Photo, Weather, Timer, Workout, Phone, Camera, Gear, Grid, Browser, Calculator, Clock, Contact, Files, Maps, Home) }

@Composable
private fun ChoiceStrip(strip: Strip, tile: PinnedTile, onChange: ((PinnedTile) -> PinnedTile) -> Unit) {
    val tokens = Brise.tokens

    @Composable
    fun Swatch(name: String, fill: Color, isChosen: Boolean, onClick: () -> Unit, content: @Composable () -> Unit = {}) = Box(
        Modifier
            .semantics { selected = isChosen; contentDescription = name }
            .pressable(onClick, role = Role.RadioButton)
            .background(fill, tokens.shapeControl)
            .border(tokens.borderWidth, if (isChosen) tokens.colorTextPrimary else Color.Transparent, tokens.shapeControl)
            .size(tokens.sizeTouchTarget),
        Alignment.Center,
    ) { content() }

    Row(
        Modifier.fillMaxWidth().background(tokens.colorSurface).horizontalScroll(rememberScrollState()).padding(horizontal = tokens.space4, vertical = tokens.space3),
        Arrangement.spacedBy(tokens.space2),
    ) {
        when (strip) {
            Strip.Color -> Accent.entries.forEach { accent ->
                Swatch(accent.properName, accent.fill(), (tile.color ?: tokens.accent) == accent, {
                    // Choosing the Accent gives the Tile back to it, so that it follows the next change.
                    onChange { it.copy(color = accent.takeIf { chosen -> chosen != tokens.accent }) }
                })
            }
            Strip.Icon -> TILE_ICONS.forEach { icon ->
                // Choosing the chosen one again gives the app its own icon back.
                Swatch(icon.name, tokens.colorAccentFill, tile.icon == icon.name, { onChange { it.copy(icon = icon.name.takeIf { name -> name != it.icon }) } }) {
                    Icon(icon, color = tokens.colorTextOnAccent, weight = ICON_WEIGHT_ON_TILE)
                }
            }
        }
    }
}
