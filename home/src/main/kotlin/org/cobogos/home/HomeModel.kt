package org.cobogos.home

import android.content.Intent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.cobogos.home.apps.App
import org.cobogos.home.apps.AppRepository
import org.cobogos.home.apps.Directory
import org.cobogos.home.apps.Letter
import org.cobogos.home.apps.SearchResults
import org.cobogos.home.apps.byLetter
import org.cobogos.home.apps.search
import org.cobogos.home.grid.PinnedTile
import org.cobogos.home.grid.Spot
import org.cobogos.home.grid.TileGridState
import org.cobogos.home.grid.TileId
import org.cobogos.home.grid.nextSize
import org.cobogos.home.grid.sizesFor
import org.cobogos.home.grid.units
import org.cobogos.home.tiles.MediaFacts
import org.cobogos.home.tiles.NotificationFacts
import org.cobogos.home.tiles.PlatformSources
import org.cobogos.home.tiles.TileKey
import org.cobogos.home.tiles.TileStore
import org.cobogos.home.tiles.derive
import org.cobogos.home.ui.HomeState
import org.cobogos.home.ui.TileModel
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileTemplate

/** Joins the arrangement of the user, the apps of the phone, and what each app has to show. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeModel(
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val apps: AppRepository,
    private val directory: Directory,
    private val sources: PlatformSources,
    private val store: TileStore,
    private val grids: GridStore,
    private val preferences: PreferenceStore,
) {
    private data class Installed(val apps: List<App>, val refusing: Set<String>)
    private class Sorted(val all: Installed, val byId: Map<TileId, App>, val letters: List<Letter>)
    private data class Sources(val published: Map<TileKey, TileContent>, val notifications: Map<String, List<NotificationFacts>>, val media: Map<String, MediaFacts>)

    private val installed = MutableStateFlow<Installed?>(null)
    private val grid = MutableStateFlow<TileGridState?>(null)
    private val recent = MutableStateFlow(emptyList<TileId>())
    private val query = MutableStateFlow("")
    private val settings by lazy { directory.settings() }

    private val said = combine(store.published, sources.notifications, sources.media, ::Sources)

    private val results = combine(query, installed.filterNotNull(), ::Pair).mapLatest { (text, all) ->
        if (text.isBlank()) SearchResults()
        else SearchResults(all.apps.search(text) { it.name }.take(MOST_RESULTS), withContext(io) { directory.people(text) }, settings.search(text) { it.name }.take(MOST_RESULTS))
    }.stateIn(scope, SharingStarted.Eagerly, SearchResults())

    /** What only an app coming or going changes. It is put in order once, and not at each notification. */
    private val sorted = installed.filterNotNull().map { all -> Sorted(all, all.apps.associateBy { it.id }, byLetter(all.apps)) }

    /** Apart from the search, so that a key pressed does not go over every Tile. */
    private val tiles = combine(sorted, grid.filterNotNull(), said) { apps, grid, said -> apps to grid.tiles.mapNotNull { tile -> modelOf(tile, apps.byId, apps.all, said) } }.distinctUntilChanged()

    val state: StateFlow<HomeState> = combine(tiles, recent, results) { (apps, tiles), recent, results ->
        HomeState(tiles, apps.letters, recent.mapNotNull(apps.byId::get), results)
    }.stateIn(scope, SharingStarted.Eagerly, HomeState())

    init {
        scope.launch {
            // A static Tile shows nothing of its app, and a profile's Tile takes nothing from the owner's.
            grid.filterNotNull().map { now -> now.tiles.filter { !it.static && it.id.user == 0L }.mapTo(HashSet()) { TileKey(it.id.packageName, it.id.tile) } }.distinctUntilChanged().collect(store::watch)
        }
        scope.launch {
            reload()
            apps.changes.collect { removed ->
                if (removed != null && withContext(io) { !apps.isInstalled(TileId(removed, "")) }) store.forget(removed)
                reload()
            }
        }
    }

    private suspend fun reload() {
        val (now, kept) = withContext(io) {
            val all = apps.load()
            val present = all.mapTo(HashSet()) { it.id }
            val before = grid.value ?: grids.load() ?: apps.factoryGrid()
            // An app that only cannot be opened now, being updated or in a paused profile, keeps its place.
            Installed(all, all.map { it.id.packageName }.distinct().filterTo(HashSet(), apps::refusesDerived)) to before.keepOnly { it.copy(tile = null) in present || apps.isInstalled(it) }
        }
        installed.value = now
        if (grid.value == null) grid.value = kept else grid.update { current -> current?.keepOnly { id -> kept.isPinned(id) || now.apps.any { it.id == id } } }
        grid.value?.let(grids::save)
    }

    private fun modelOf(tile: PinnedTile, byId: Map<TileId, App>, all: Installed, said: Sources): TileModel? {
        val app = byId[tile.id.copy(tile = null)] ?: return null
        val offer = tile.id.tile?.let { store.offers.value[TileKey(tile.id.packageName, it)] }
        val content = contentOf(tile, all, said)
        return TileModel(tile, if (offer != null) app.copy(name = offer.name) else app, content)
    }

    private fun contentOf(tile: PinnedTile, all: Installed, said: Sources): TileContent {
        if (tile.static) return TileContent.Icon
        val packageName = tile.id.packageName
        // What an app publishes is preferred over what the system derives. A profile's Tile takes neither from the owner's app.
        val content = when {
            tile.id.user != 0L -> TileContent.Icon
            else -> said.published[TileKey(packageName, tile.id.tile)]
                ?: if (tile.id.tile != null || packageName in all.refusing) TileContent.Icon else derive(said.notifications[packageName].orEmpty(), said.media[packageName])
        }
        return fitting(tile, if (tile.hidesContent) hidden(content) else content)
    }

    /** A Small tile has no room for words, but it does for how many there are. */
    private fun fitting(tile: PinnedTile, content: TileContent): TileContent =
        if (content is TileContent.Text && tile.size !in sizesFor(TileTemplate.Text, preferences.preferences.value.density)) TileContent.Count(content.count) else content

    /** With its content hidden, a Tile says only that there is something. */
    private fun hidden(content: TileContent): TileContent = when (content) {
        is TileContent.Text -> TileContent.Count(content.count)
        is TileContent.Count -> content
        else -> TileContent.Icon
    }

    fun search(text: String) {
        query.value = text
    }

    /** The app was opened: it leads the recent ones. */
    fun opened(id: TileId) = recent.update { (listOf(id) + (it - id)).take(MOST_RECENT) }

    /** Takes an app from the recent ones, or with null all of them. */
    fun forget(id: TileId?) = recent.update { if (id == null) emptyList() else it - id }

    /** Back to the factory arrangement. */
    fun reset() {
        scope.launch { arrangeAs(withContext(io) { apps.factoryGrid() }) }
    }

    fun offerOf(id: TileId): Intent? = id.tile?.let { store.offers.value[TileKey(id.packageName, it)]?.open }

    private val units get() = preferences.preferences.value.density.units

    fun pin(id: TileId) = arrange { it.pin(id, units) }
    fun unpin(id: TileId) = arrange { it.unpin(id, units) }

    /** The user dropped a Tile, and these are where the Tiles are now. */
    fun place(spots: Map<TileId, Spot>) = arrange { it.place(spots, units) }
    fun change(id: TileId, change: (PinnedTile) -> PinnedTile) = arrange { it.change(id, change) }

    fun resize(id: TileId) {
        val density = preferences.preferences.value.density
        val shown = state.value.tiles.find { it.pinned.id == id }?.content ?: TileContent.Icon
        // A Text Tile made Small becomes a Count, so the sizes of both are open to it.
        val content = if (shown is TileContent.Count) TileContent.Icon else shown
        val before = resizing?.takeIf { it.first == id }?.second ?: grid.value ?: return
        arrange { grid -> grid[id]?.let { grid.resize(id, nextSize(it, content, density), density.units, before) } ?: grid }
        resizing = id to before
    }

    /** The Tile last resized, and the grid before that, until anything else changes it. */
    private var resizing: Pair<TileId, TileGridState>? = null

    private fun arrange(change: (TileGridState) -> TileGridState) {
        resizing = null
        grid.update { it?.let(change) }
        grid.value?.let(grids::save)
    }

    private fun arrangeAs(next: TileGridState) = arrange { next }

    private companion object {
        const val MOST_RESULTS = 5
        const val MOST_RECENT = 5
    }
}
