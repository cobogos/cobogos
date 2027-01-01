package org.cobogos.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.github.takahirom.roborazzi.captureRoboImage
import org.cobogos.brise.Brise
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.CornerStyle
import org.cobogos.brise.GridDensity
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Theme
import org.cobogos.brise.WallpaperPlace
import org.cobogos.home.apps.Person
import org.cobogos.home.apps.SearchResults
import org.cobogos.home.apps.SettingEntry
import org.cobogos.home.personal.PersonalizationScreen
import org.cobogos.home.recents.RecentTask
import org.cobogos.home.recents.RecentsScreen
import org.cobogos.home.ui.APP_LIST
import org.cobogos.home.ui.HomeScreen
import org.cobogos.home.ui.HomeUi
import org.cobogos.home.ui.SHELF
import org.cobogos.home.ui.Strip
import org.cobogos.home.ui.TILE_GRID
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class HomeScreenshotTest(private val theme: Theme, private val corner: CornerStyle) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}_{1}")
        fun matrix() = Theme.entries.flatMap { theme -> CornerStyle.entries.map { arrayOf<Any>(theme, it) } }
    }

    private val preferences = BrisePreferences(theme = theme, corner = corner, motion = MotionLevel.Reduced)

    private fun capture(name: String, page: Int = TILE_GRID, with: BrisePreferences = preferences, results: SearchResults = SearchResults(), setUp: HomeUi.() -> Unit = {}) =
        captureRoboImage("src/test/screenshots/${name}_${theme}_$corner.png".lowercase()) {
            BriseTheme(with) { Screen(page, results, setUp) }
        }

    @Composable
    private fun Screen(page: Int, results: SearchResults, setUp: HomeUi.() -> Unit) {
        val pages = rememberPagerState(page) { 3 }
        val ui = remember { HomeUi(pages, TextFieldState(if (results.isEmpty) "" else "ca")).apply(setUp) }
        HomeScreen(Samples.state.copy(results = results), RecordingActions(), ui, Modifier.fillMaxSize().background(Brise.tokens.colorBackground))
    }

    @Test fun grid() = capture("grid")

    /** The picture is drawn apart from Home, as Android draws it: a Tile that cut through more than Home would show here. */
    @Test fun gridWithTheWallpaperInside() = captureRoboImage("src/test/screenshots/grid_inside_${theme}_$corner.png".lowercase()) {
        BriseTheme(preferences.copy(wallpaperPlace = WallpaperPlace.Inside)) {
            val tokens = Brise.tokens
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(tokens.colorPaletteMareFill, tokens.colorNeutralOffWhite, tokens.colorPaletteCobogoFill)))) {
                Box(Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                    HomeScreen(Samples.state, RecordingActions(), remember { HomeUi(PagerState(TILE_GRID) { 3 }) }, inside = true)
                }
            }
        }
    }

    @Test fun gridAtSix() = capture("grid_six", with = preferences.copy(density = GridDensity.Six))

    @Test fun arranging() = capture("arranging") { arrangement.held = Samples.id("Messages"); strip = Strip.Color }

    @Test fun appList() = capture("apps", APP_LIST)

    @Test fun appHeld() = capture("apps_held", APP_LIST) { heldApp = Samples.id("Maps") }

    @Test fun shelf() = capture("shelf", SHELF)

    @Test fun search() = capture("search", SHELF, results = SearchResults(Samples.apps.filter { it.name.startsWith("Ca") }, listOf(Person("Carla", "")), listOf(SettingEntry("Mobile data", ""))))

    @Test fun recents() = screen("recents") {
        RecentsScreen(listOf("Notes", "Music", "Messages").mapIndexed { index, name -> RecentTask(index, Samples.app(name), Samples.artwork.takeIf { index == 1 }) }, true, false, {}, {}, {}, {}, { _, _ -> }, {})
    }

    @Test fun personalTheme() = personal(0)

    @Test fun personalColors() = personal(1)

    @Test fun personalHome() = personal(2)

    private fun personal(page: Int) = screen("personal_$page") { PersonalizationScreen(preferences, {}, {}, {}, pages = rememberPagerState(page) { 3 }) }

    @Test fun personalAsking() = screen("personal_asking") { PersonalizationScreen(preferences, {}, {}, {}, {}) }

    private fun screen(name: String, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/${name}_${theme}_$corner.png".lowercase()) { BriseTheme(preferences, content) }
}
