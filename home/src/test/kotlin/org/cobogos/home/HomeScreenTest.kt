package org.cobogos.home

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Velocity
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import kotlin.math.roundToInt
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.WallpaperPlace
import org.cobogos.home.apps.SearchResults
import org.cobogos.home.apps.byLetter
import org.cobogos.home.apps.webSearch
import org.cobogos.home.grid.Spot
import org.cobogos.home.grid.TileGridState
import org.cobogos.home.grid.TileId
import org.cobogos.home.ui.AppList
import org.cobogos.home.ui.HomeActions
import org.cobogos.home.ui.HomeScreen
import org.cobogos.home.ui.HomeUi
import org.cobogos.home.ui.TILE_GRID
import org.cobogos.home.ui.TileMotion
import org.cobogos.home.ui.rememberHomeUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class HomeScreenTest {
    @get:Rule val compose = createComposeRule()
    private var state by mutableStateOf(Samples.state)
    private val recorded = RecordingActions()

    /** Applies a move to the grid, as Home does, so that dragging meets a grid that answers. */
    private val actions = object : HomeActions by recorded {
        override fun place(spots: Map<TileId, Spot>) {
            recorded.place(spots)
            val placed = TileGridState(state.tiles.map { it.pinned }).place(spots, 4)
            state = state.copy(tiles = state.tiles.map { it.copy(pinned = placed[it.pinned.id]!!) })
        }
    }
    private lateinit var ui: HomeUi
    private lateinit var back: OnBackPressedDispatcher

    private fun show(motion: MotionLevel = MotionLevel.Reduced) {
        compose.setContent {
            BriseTheme(BrisePreferences(motion = motion)) {
                ui = rememberHomeUi()
                back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
                HomeScreen(state, actions, ui)
            }
        }
        compose.waitForIdle()
    }

    private fun tile(name: String) = compose.onNodeWithContentDescription(name)

    @Test
    fun `tapping a tile opens its app, in both motion levels`() {
        show(MotionLevel.Full)
        tile("Phone").performClick()
        compose.waitForIdle()
        assertEquals(listOf("open sample.phone"), recorded.log)
    }

    @Test
    fun `back from an app, the tiles are in their place again`() {
        show(MotionLevel.Full)
        tile("Phone").performClick()
        compose.waitForIdle()
        assertEquals(TileMotion.Phase.Gone, ui.motion.phase)
        compose.runOnUiThread { ui.comeBack() }
        compose.waitForIdle()
        assertEquals(TileMotion.Phase.Still, ui.motion.phase)
    }

    /** Until the app was asked for, with Tiles still on the screen. */
    private fun openAndStop() {
        show(MotionLevel.Full)
        compose.mainClock.autoAdvance = false
        tile("Phone").performClick()
        repeat(60) { if (recorded.log.isEmpty()) compose.mainClock.advanceTimeByFrame() }
        assertEquals(listOf("open sample.phone"), recorded.log)
        assertEquals(TileMotion.Phase.Leaving, ui.motion.phase)
    }

    @Test
    fun `the app is asked for while the last tile leaves, and only once`() {
        openAndStop()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(TileMotion.Phase.Gone, ui.motion.phase)
        assertEquals(listOf("open sample.phone"), recorded.log)
    }

    @Test
    fun `an app that closes before the tiles are gone brings them back`() {
        openAndStop()
        compose.runOnUiThread { ui.comeBack() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(TileMotion.Phase.Still, ui.motion.phase)
    }

    @Test
    fun `tiles stay when nothing opens`() {
        openAndStop()
        compose.runOnUiThread { ui.motion.settle() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(TileMotion.Phase.Still, ui.motion.phase)
    }

    @Test
    fun `an app that never came leaves no empty Home when Home is asked for`() {
        show(MotionLevel.Full)
        tile("Phone").performClick()
        compose.waitForIdle()
        compose.runOnUiThread { ui.comeHome() }
        compose.waitForIdle()
        assertEquals(TileMotion.Phase.Still, ui.motion.phase)
    }

    @Test
    fun `a tile held at the bottom comes up with its controls, above the command bar`() {
        show()
        tile("Calendar").performTouchInput { longClick(Offset(centerX, height * 0.3f)) }
        compose.waitForIdle()
        val control = tile("Change the size of Calendar").assertIsDisplayed().getUnclippedBoundsInRoot()
        val bar = compose.onNodeWithText("Static").getUnclippedBoundsInRoot()
        assertTrue("$control over $bar", control.bottom <= bar.top)
        compose.runOnIdle { ui.letGo() }
        tile("Settings").performTouchInput { longClick() }
        compose.waitForIdle()
        val edge = compose.onRoot().getUnclippedBoundsInRoot().right
        assertTrue("beside the edge, whole", tile("Unpin Settings").getUnclippedBoundsInRoot().right <= edge)
    }

    @Test
    fun `nothing of the app list passes under the status bar`() {
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 80, 0, 0)).build())) {
                BriseTheme(BrisePreferences(motion = MotionLevel.Reduced)) { AppList(state.letters, null, {}, {}) }
            }
        }
        compose.onNodeWithText("apps").assertIsDisplayed()
        compose.onNodeWithText("Camera").performTouchInput { swipe(center, center - Offset(0f, 380f), 1_000) }
        compose.waitForIdle()
        val tops = Samples.apps.flatMap { compose.onAllNodesWithText(it.name).fetchSemanticsNodes() }.map { it.boundsInRoot }.filter { it.height > 0 }.map { it.top }
        assertTrue("$tops", tops.isNotEmpty() && tops.all { it >= 80f })
    }

    @Test
    fun `holding a tile offers its controls, and back lets it go`() {
        show()
        tile("Camera").performTouchInput { longClick() }
        assertEquals(Samples.id("Camera"), ui.arrangement.held)
        tile("Change the size of Camera").performClick()
        compose.onNodeWithText("Static").performClick()
        assertEquals("resize sample.camera", recorded.log.first())
        assertEquals(2, recorded.log.size)
        compose.runOnIdle { back.onBackPressed() }
        compose.waitForIdle()
        assertNull(ui.arrangement.held)
        compose.onAllNodesWithText("Static").assertCountEquals(0)
    }

    @Test
    fun `while arranging, a tap outside the held tile lets it go and opens nothing`() {
        show()
        tile("Camera").performTouchInput { longClick() }
        tile("Phone").performClick()
        assertNull("on another tile", ui.arrangement.held)
        tile("Camera").performTouchInput { longClick() }
        tile("Camera").performClick()
        assertEquals("on the tile itself", Samples.id("Camera"), ui.arrangement.held)
        tile("Phone").performTouchInput { longClick() }
        assertEquals("holding another", Samples.id("Phone"), ui.arrangement.held)
        tile("Unpin Phone").performClick()
        assertEquals(listOf("unpin sample.phone"), recorded.log)
    }

    /** The column a Tile is at. A lifted one is a little to the side of it. */
    private fun column(name: String) = (tile(name).getUnclippedBoundsInRoot().left.value / 86).roundToInt()

    /** Holds Phone and takes it over Camera, in steps with no time for the finger to rest. */
    private fun dragPhoneOverCamera() {
        val phone = tile("Phone")
        phone.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(700)
        assertEquals(Samples.id("Phone"), ui.arrangement.held)
        compose.mainClock.autoAdvance = false
        phone.performTouchInput { moveBy(Offset(60f, 0f)) }
        phone.performTouchInput { moveBy(Offset(width * 1.06f - 60f, 0f)) }
        compose.mainClock.advanceTimeBy(50)
        assertEquals(Samples.id("Phone"), ui.arrangement.dragged)
    }

    private fun letGo() {
        compose.onRoot().performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun `holding and dragging in one gesture moves a tile, and the others make room once the finger rests`() {
        show()
        val (phone, camera) = column("Phone") to column("Camera")
        dragPhoneOverCamera()
        assertEquals("nothing moves under a finger on its way", camera, column("Camera"))
        compose.mainClock.advanceTimeBy(300)
        assertEquals("they trade places", phone, column("Camera"))
        assertEquals("and nothing is kept before the tile is let go", emptyList<String>(), recorded.log)
        letGo()
        assertEquals(phone to camera, column("Camera") to column("Phone"))
        assertNull(ui.arrangement.dragged)
        assertEquals("the page does not turn while a tile is dragged", TILE_GRID, ui.pages.currentPage)
        assertEquals("the end of a drag is not a tap", listOf("place ${state.tiles.size}"), recorded.log)
    }

    @Test
    fun `a tile taken back to where it was puts the others back, and keeps nothing`() {
        show()
        val before = column("Camera")
        dragPhoneOverCamera()
        compose.mainClock.advanceTimeBy(300)
        compose.onRoot().performTouchInput { moveBy(Offset(-width * 0.26f, 0f)) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(600)
        assertEquals(before, column("Camera"))
        letGo()
        assertEquals(emptyList<String>(), recorded.log)
    }

    @Test
    fun `a tile dropped before the others made room takes its place all the same`() {
        show()
        val camera = column("Camera")
        dragPhoneOverCamera()
        letGo()
        assertEquals(camera, column("Phone"))
    }

    /** Counts what reaches the stretch of Android at the end of a page. */
    private class Stretch : OverscrollEffect {
        var pulls = 0
        override val isInProgress = false
        override fun applyToScroll(delta: Offset, source: NestedScrollSource, performScroll: (Offset) -> Offset): Offset {
            val used = performScroll(delta)
            if (used.y != delta.y) pulls++
            return used
        }
        override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) { performFling(velocity) }
    }

    @Test
    fun `with the wallpaper inside the tiles, the page does not stretch past its end`() {
        val stretch = Stretch()
        val factory = object : OverscrollFactory {
            override fun createOverscrollEffect() = stretch
            override fun equals(other: Any?) = other === this
            override fun hashCode() = 1
        }
        var place by mutableStateOf(WallpaperPlace.Behind)
        compose.setContent {
            BriseTheme(BrisePreferences(motion = MotionLevel.Reduced, wallpaperPlace = place)) {
                CompositionLocalProvider(LocalOverscrollFactory provides factory) { HomeScreen(state, actions, rememberHomeUi(), inside = place == WallpaperPlace.Inside) }
            }
        }
        compose.onRoot().performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertTrue("behind them it does", stretch.pulls > 0)
        compose.runOnIdle { place = WallpaperPlace.Inside; stretch.pulls = 0 }
        compose.onRoot().performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertEquals(0, stretch.pulls)
    }

    @Test
    fun `the pages turn sideways, and back returns to the grid`() {
        show()
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.onNodeWithText("apps").assertIsDisplayed()
        compose.runOnIdle { back.onBackPressed() }
        compose.waitForIdle()
        assertEquals(TILE_GRID, ui.pages.currentPage)
        compose.onRoot().performTouchInput { swipeRight() }
        compose.onNodeWithText("Recent", ignoreCase = true).assertExists()
    }

    @Test
    fun `asking for home while it is on screen returns to the grid, in full motion too`() {
        show(MotionLevel.Full)
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("Clock").performTouchInput { longClick() }
        // As the activity does it: from outside the composition, which has no clock for the motion.
        compose.runOnUiThread { ui.comeHome() }
        compose.waitForIdle()
        assertEquals(TILE_GRID, ui.pages.currentPage)
        assertNull(ui.heldApp)
    }

    @Test
    fun `an app held in the list can be pinned or unpinned`() {
        show()
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.onNodeWithText("Clock").performTouchInput { longClick() }
        compose.onNodeWithText("Pin to Tile Grid").performClick()
        compose.onNodeWithText("Camera").performTouchInput { longClick() }
        compose.onNodeWithText("Unpin from Tile Grid").performClick()
        assertEquals(listOf("pin sample.clock", "unpin sample.camera"), recorded.log)
    }

    @Test
    fun `an app held in the list shows its information, and can be uninstalled unless it came with the phone`() {
        show()
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.onNodeWithText("Clock").performTouchInput { longClick() }
        compose.onAllNodesWithText("Uninstall").assertCountEquals(0)
        compose.onNodeWithText("App info").performClick()
        compose.onNodeWithText("Maps").performTouchInput { longClick() }
        compose.onNodeWithText("Uninstall").performClick()
        assertEquals(listOf("info sample.clock", "uninstall sample.maps"), recorded.log)
        assertNull(ui.heldApp)
    }

    @Test
    fun `the bar never covers the app that is held`() {
        val names = (10..60).map { "App $it" }
        state = state.copy(letters = byLetter(names.map(Samples::app)))
        show()
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.waitForIdle()
        val bottom = compose.onRoot().fetchSemanticsNode().size.height
        val lowest = names.last { name -> compose.onAllNodesWithText(name).fetchSemanticsNodes().any { it.positionInRoot.y + it.size.height / 2 < bottom } }
        compose.onNodeWithText(lowest).performTouchInput { longClick() }
        compose.waitForIdle()
        val row = compose.onNodeWithText(lowest).fetchSemanticsNode()
        val bar = compose.onNodeWithText("App info").fetchSemanticsNode().positionInRoot.y
        assertTrue("$lowest ends at ${row.positionInRoot.y + row.size.height}, under the bar at $bar", row.positionInRoot.y + row.size.height <= bar)
    }

    @Test
    fun `enter opens the first result`() {
        state = state.copy(results = SearchResults(listOf(Samples.app("Calculator"))))
        show()
        compose.onRoot().performTouchInput { swipeRight() }
        val field = compose.onNodeWithContentDescription("Apps, people, settings, web")
        field.performTextInput("ca")
        field.performImeAction()
        assertEquals(listOf("open sample.calculator"), recorded.log)
        assertNotEquals("", ui.query.text.toString())
    }

    @Test
    fun `what the phone does not have is searched on the web`() {
        show()
        compose.onRoot().performTouchInput { swipeRight() }
        val field = compose.onNodeWithContentDescription("Apps, people, settings, web")
        field.performTextInput("bolo de rolo")
        assertEquals("nothing leaves the phone while typing", emptyList<String>(), recorded.log)
        field.performImeAction()
        compose.onNodeWithText("Search Google").performClick()
        assertEquals(listOf("web bolo de rolo", "web bolo de rolo"), recorded.log)
        assertEquals("https://www.google.com/search?q=p%C3%A3o%20%26%20caf%C3%A9", webSearch(" pão & café ").toString())
    }
}
