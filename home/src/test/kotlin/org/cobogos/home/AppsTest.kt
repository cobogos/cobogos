package org.cobogos.home

import androidx.compose.foundation.pager.PagerState
import android.content.pm.ApplicationInfo
import androidx.compose.ui.graphics.Color
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Theme
import org.cobogos.brise.resolve
import org.cobogos.home.apps.App
import org.cobogos.home.apps.byLetter
import org.cobogos.home.apps.isRemovable
import org.cobogos.home.apps.search
import org.cobogos.home.grid.Cell
import org.cobogos.home.grid.TileId
import org.cobogos.home.system.DarkMarks
import org.cobogos.home.ui.APP_LIST
import org.cobogos.home.ui.DarkBars
import org.cobogos.home.ui.HomeUi
import org.cobogos.home.ui.TILE_GRID
import org.cobogos.home.ui.countText
import org.cobogos.home.ui.darkBars
import org.cobogos.home.ui.darkOnWallpaper
import org.cobogos.home.ui.delaysOf
import org.cobogos.home.ui.headingPositions
import org.cobogos.home.ui.mediaActions
import org.cobogos.home.ui.over
import org.cobogos.home.ui.visible
import org.cobogos.home.ui.wallpaperScrim
import org.cobogos.tiles.TileAction
import org.cobogos.tiles.TileActionIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppsTest {
    private fun apps(vararg names: String) = names.map { App(Samples.id(it), it) }

    @Test
    fun `apps go under their letter, accents aside, and other names come first`() {
        val letters = byLetter(apps("Zebra", "Éden", "eBook", "99", "日本", "Agenda"))
        assertEquals(listOf('#', 'a', 'e', 'z'), letters.map { it.letter })
        assertEquals(listOf("eBook", "Éden"), letters[2].apps.map { it.name })
        assertEquals(mapOf('#' to 1, 'a' to 4, 'e' to 6, 'z' to 9), headingPositions(letters))
    }

    @Test
    fun `an app that came with the phone cannot be removed, even once updated`() {
        fun removable(flags: Int) = ApplicationInfo().also { it.flags = flags }.isRemovable
        assertTrue(removable(ApplicationInfo.FLAG_HAS_CODE))
        assertEquals(false, removable(ApplicationInfo.FLAG_SYSTEM))
        assertEquals(false, removable(ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))
    }

    @Test
    fun `a search ignores accents and puts names that start with it first`() {
        assertEquals(listOf("Café", "Cafeteria", "My Cafe", "Decaf"), listOf("Decaf", "Cafeteria", "My Cafe", "Café", "Tea").search("cáf") { it })
        assertEquals(emptyList<String>(), listOf("a").search("  ") { it })
    }

    @Test
    fun `the tiles nearest the top left come first, and the tapped one goes last`() {
        val full = BrisePreferences().resolve()
        val places = mapOf(Samples.id("a") to Cell(0, 0, 2, 2), Samples.id("b") to Cell(2, 0, 2, 2), Samples.id("c") to Cell(0, 2, 4, 2))
        val delays = delaysOf(places, Samples.id("a"), full)
        assertTrue(delays.getValue(Samples.id("a")) > delays.getValue(Samples.id("c")))
        assertEquals(0f, delaysOf(places, null, full).getValue(Samples.id("a")))
        assertEquals(setOf(0f), delaysOf(places, Samples.id("a"), BrisePreferences(motion = MotionLevel.Reduced).resolve()).values.toSet())
    }

    @Test
    fun `only the tiles on screen take part`() {
        val places = mapOf(Samples.id("a") to Cell(0, 0, 4, 2), Samples.id("b") to Cell(0, 2, 4, 2), Samples.id("c") to Cell(0, 9, 4, 2))
        assertEquals(setOf(Samples.id("b")), visible(places, scrolled = 200, viewport = 300, width = 400).keys)
    }

    @Test
    fun `one color stands for a tint over a darkened picture`() {
        val tint = Color(0.8f, 0.4f, 0.2f, 0.5f)
        val one = over(0.4f, tint)
        // Over a white picture: darkened and then tinted, or both at once.
        listOf(tint.red to one.red, tint.green to one.green, tint.blue to one.blue).forEach { (color, both) ->
            assertEquals(color * 0.5f + (1 - 0.4f) * 0.5f, both * one.alpha + (1 - one.alpha), 0.01f)
        }
        assertEquals(0f, over(0f, tint.copy(alpha = 0f)).alpha, 0f)
    }

    @Test
    fun `the wallpaper is darkened below the factory opacity only`() {
        fun scrim(opacity: Float) = wallpaperScrim(BrisePreferences(tileOpacity = opacity).resolve(), 0.85f)
        assertEquals(0f, scrim(1f))
        assertEquals(0f, scrim(0.85f))
        assertTrue(scrim(0.8f) > 0f)
        assertEquals(0.55f, scrim(0f))
    }

    @Test
    fun `what is drawn on the wallpaper follows it, and the theme only when it is unknown`() {
        for (theme in Theme.entries) {
            val tokens = BrisePreferences(theme = theme).resolve()
            assertEquals(true, darkOnWallpaper(tokens, 0f, true))
            assertEquals(false, darkOnWallpaper(tokens, 0f, false))
            assertEquals("the scrim makes any wallpaper dark", false, darkOnWallpaper(tokens, 0.3f, true))
            assertEquals(theme == Theme.Light, darkOnWallpaper(tokens, 0f, null))
        }
    }

    @Test
    fun `each bar of the phone is read over what is behind it, in both themes`() {
        val marks = DarkMarks(top = true, bottom = false)
        for (theme in Theme.entries) {
            val tokens = BrisePreferences(theme = theme).resolve()
            val light = theme == Theme.Light
            val ui = HomeUi(PagerState(TILE_GRID) { 3 })
            assertEquals(DarkBars(status = true, navigation = false), ui.darkBars(tokens, 0f, marks, inside = false))
            assertEquals("not on the picture", DarkBars(light, light), ui.darkBars(tokens, 0f, marks, inside = true))
            ui.heldApp = TileId("a", "b")
            assertEquals("the command bar is behind the buttons", DarkBars(status = true, navigation = light), ui.darkBars(tokens, 0f, marks, inside = false))
            assertEquals(DarkBars(light, light), HomeUi(PagerState(APP_LIST) { 3 }).darkBars(tokens, 0f, marks, inside = false))
        }
    }

    @Test
    fun `with little room, play stays, then next`() {
        val all = listOf(TileActionIcon.Previous, TileActionIcon.Pause, TileActionIcon.Next).map { TileAction(it.name, null, it) }
        assertEquals(listOf("Pause"), mediaActions(all, 1).map { it.label })
        assertEquals(listOf("Pause", "Next"), mediaActions(all, 2).map { it.label })
        assertEquals(all, mediaActions(all, 3))
    }

    @Test
    fun `a long count is cut`() = assertEquals(listOf("7", "99", "99+"), listOf(7, 99, 100).map(::countText))
}
