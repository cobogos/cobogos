package org.cobogos.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.GridDensity
import org.cobogos.home.grid.PinnedTile
import org.cobogos.home.ui.TileModel
import org.cobogos.home.ui.TileView
import org.cobogos.home.ui.spellLeft
import org.cobogos.tiles.TileAction
import org.cobogos.tiles.TileActionIcon
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h914dp-xhdpi")
class ValueTileTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `the button of a wide tile keeps its size at six units across`() {
        val content = TileContent.Value("2:48", "Paused", action = TileAction("Resume", null, TileActionIcon.Play))
        val app = Samples.apps.first()
        compose.setContent {
            BriseTheme(BrisePreferences(density = GridDensity.Six)) {
                // The size it has on a screen 411 wide.
                Box(Modifier.size(255.dp, 123.dp)) { TileView(TileModel(PinnedTile(app.id, TileSize.Wide), app, content)) }
            }
        }
        val button = compose.onNodeWithContentDescription("Resume").getUnclippedBoundsInRoot()
        assertTrue("$button", button.bottom - button.top >= 44.dp && button.right - button.left >= 44.dp)
        assertTrue("$button", button.top >= 0.dp && button.bottom <= 123.dp)
    }

    @Test
    fun `time left is written as Clock writes it`() {
        assertEquals(listOf("5:00", "4:59", "12:05", "1:04:05", "0:00"), listOf(299_500L, 299_000L, 725_000L, 3_845_000L, -1L).map(::spellLeft))
    }
}
