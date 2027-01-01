package org.cobogos.home

import android.content.Context
import android.os.Bundle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.cobogos.brise.Accent
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.Theme
import org.cobogos.brise.WallpaperPlace
import org.cobogos.home.apps.App
import org.cobogos.home.apps.AppRepository
import org.cobogos.home.apps.Directory
import org.cobogos.home.apps.Person
import org.cobogos.home.apps.SettingEntry
import org.cobogos.home.grid.PinnedTile
import org.cobogos.home.grid.Spot
import org.cobogos.home.grid.TileGridState
import org.cobogos.home.grid.layoutOf
import org.cobogos.home.grid.TileId
import org.cobogos.home.tiles.MediaFacts
import org.cobogos.home.tiles.NotificationFacts
import org.cobogos.home.tiles.PlatformSources
import org.cobogos.home.tiles.PublishLimit
import org.cobogos.home.tiles.TileKey
import org.cobogos.home.tiles.TileStore
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileResult
import org.cobogos.tiles.TileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeModelTest {
    @get:Rule val folder = TemporaryFolder()

    private val phone = object : AppRepository {
        var all = listOf("Mail", "Music", "Notes").map(Samples::app)
        var paused = emptySet<String>()
        var refusing = emptySet<String>()
        override val changes = MutableSharedFlow<String?>()
        override fun load() = all
        override fun isInstalled(id: TileId) = id.packageName in paused || all.any { it.id.packageName == id.packageName }
        override fun open(id: TileId, options: Bundle?) = true
        override fun showInfo(id: TileId) = true
        override fun removal(id: TileId) = null
        override fun refusesDerived(packageName: String) = packageName in refusing
        override fun factoryGrid() = TileGridState(listOf(PinnedTile(Samples.id("Music"), TileSize.Wide), PinnedTile(Samples.id("Mail"), TileSize.Medium)))
    }
    private val sources = object : PlatformSources {
        override val notifications = MutableStateFlow(emptyMap<String, List<NotificationFacts>>())
        override val media = MutableStateFlow(emptyMap<String, MediaFacts>())
    }
    private val directory = object : Directory {
        override fun people(query: String) = listOf(Person("Maria", "uri"))
        override fun settings() = listOf(SettingEntry("Mobile data", "data"), SettingEntry("Sound", "sound"))
    }
    private val saved = RuntimeEnvironment.getApplication().getSharedPreferences("test", Context.MODE_PRIVATE)
    private val store by lazy { TileStore(folder.root, PublishLimit { 0 }) { _, _ -> } }

    private fun TestScope.model(): HomeModel {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        return HomeModel(TestScope(dispatcher), dispatcher, phone, directory, sources, store, GridStore(saved), LocalPreferences(saved))
    }

    private fun mail(text: String) = mapOf("sample.mail" to listOf(NotificationFacts("1", "Ana", text, 1)))
    private fun HomeModel.content(name: String) = state.value.tiles.single { it.app.name == name }.content

    @Test
    fun `a new phone starts with the factory grid, and an arrangement is kept`() = runTest {
        val home = model()
        assertEquals(listOf("Music", "Mail"), home.state.value.tiles.map { it.app.name })
        home.place(mapOf(Samples.id("Mail") to Spot(2, 0), Samples.id("Music") to Spot(0, 2)))
        home.pin(Samples.id("Notes"))
        val again = model().state.value.tiles
        assertEquals(listOf("Mail", "Music", "Notes"), again.map { it.app.name })
        assertEquals(listOf(Spot(2, 0), Spot(0, 2), Spot(0, 4)), again.map { it.pinned.spots[4] })
    }

    @Test
    fun `a tile taken through its sizes and back leaves the others where they were`() = runTest {
        val home = model()
        val before = home.state.value.tiles.map { it.pinned }
        val spots = layoutOf(before, 4)
        home.resize(Samples.id("Mail"))
        assertNotEquals(spots, layoutOf(home.state.value.tiles.map { it.pinned }, 4))
        repeat(TileSize.entries.size - 1) { home.resize(Samples.id("Mail")) }
        assertEquals(spots, layoutOf(home.state.value.tiles.map { it.pinned }, 4))
    }

    @Test
    fun `what an app publishes wins over what is derived, and clearing gives that back`() = runTest {
        val home = model()
        sources.notifications.value = mail("Hi")
        assertEquals(TileContent.Text(listOf("Ana: Hi"), 1), home.content("Mail"))
        store.publish(TileKey("sample.mail"), TileContent.Count(7))
        assertEquals(TileContent.Count(7), home.content("Mail"))
        store.clear(TileKey("sample.mail"))
        assertEquals(TileContent.Text(listOf("Ana: Hi"), 1), home.content("Mail"))
    }

    @Test
    fun `hidden content is only counted, static shows nothing, and a small tile counts`() = runTest {
        val home = model()
        val id = Samples.id("Mail")
        sources.notifications.value = mail("Hi")
        home.change(id) { it.copy(hidesContent = true) }
        assertEquals(TileContent.Count(1), home.content("Mail"))
        home.change(id) { it.copy(hidesContent = false, static = true) }
        assertEquals(TileContent.Icon, home.content("Mail"))
        home.change(id) { it.copy(static = false, size = TileSize.Small) }
        assertEquals(TileContent.Count(1), home.content("Mail"))
        home.resize(id)
        assertEquals(TileSize.Medium, home.state.value.tiles.last().pinned.size)
    }

    @Test
    fun `a static tile takes nothing from its app until it is live again`() = runTest {
        val home = model()
        val key = TileKey("sample.mail")
        store.publish(key, TileContent.Count(7))
        home.change(Samples.id("Mail")) { it.copy(static = true) }
        assertEquals(TileResult.Unseen, store.publish(key, TileContent.Count(8)))
        home.change(Samples.id("Mail")) { it.copy(static = false) }
        assertEquals(TileContent.Icon, home.content("Mail"))
        assertEquals(TileResult.Shown, store.publish(key, TileContent.Count(9)))
        assertEquals(TileContent.Count(9), home.content("Mail"))
    }

    @Test
    fun `an app can refuse derived content`() = runTest {
        phone.refusing = setOf("sample.mail")
        val home = model()
        sources.notifications.value = mail("Hi")
        assertEquals(TileContent.Icon, home.content("Mail"))
    }

    @Test
    fun `an app that is only away keeps its place, and one that is removed does not`() = runTest {
        val home = model()
        val all = phone.all
        phone.all = all.drop(1)
        phone.paused = setOf("sample.mail")
        phone.changes.emit("sample.mail")
        assertEquals(listOf("Music"), home.state.value.tiles.map { it.app.name })
        phone.all = all
        phone.changes.emit(null)
        assertEquals(listOf("Music", "Mail"), home.state.value.tiles.map { it.app.name })
        phone.paused = emptySet()
        phone.all = all.drop(1)
        phone.changes.emit("sample.mail")
        phone.all = all
        phone.changes.emit(null)
        assertEquals(listOf("Music"), home.state.value.tiles.map { it.app.name })
    }

    @Test
    fun `one search finds apps, people, and settings`() = runTest {
        val home = model()
        home.search("m")
        val results = home.state.value.results
        assertEquals(listOf("Mail", "Music"), results.apps.map { it.name })
        assertEquals(listOf("Maria"), results.people.map { it.name })
        assertEquals(listOf("Mobile data"), results.settings.map { it.name })
        home.search("")
        assertTrue(home.state.value.results.isEmpty)
    }

    @Test
    fun `the last opened app leads the recent ones`() = runTest {
        val home = model()
        listOf("Mail", "Notes", "Mail").forEach { home.opened(Samples.id(it)) }
        assertEquals(listOf("Mail", "Notes"), home.state.value.recent.map(App::name))
    }

    @Test
    fun `preferences are kept`() {
        val chosen = BrisePreferences(theme = Theme.Light, accent = Accent.entries.last(), tileOpacity = 0.4f, actionCenterOpacity = 0.9f, wallpaperPlace = WallpaperPlace.Inside, tileOpacityInside = 0.2f)
        LocalPreferences(saved).change { chosen }
        assertEquals(chosen, LocalPreferences(saved).preferences.value)
        LocalPreferences(saved).change { it.copy(tileOpacity = null) }
        assertEquals(null, LocalPreferences(saved).preferences.value.tileOpacity)
    }
}
