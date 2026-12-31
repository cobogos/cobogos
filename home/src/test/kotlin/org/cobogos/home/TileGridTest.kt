package org.cobogos.home

import kotlin.random.Random
import org.cobogos.brise.Accent
import org.cobogos.brise.GridDensity
import org.cobogos.home.grid.Cell
import org.cobogos.home.grid.PinnedTile
import org.cobogos.home.grid.TileGridState
import org.cobogos.home.grid.TileId
import org.cobogos.home.grid.actionLimit
import org.cobogos.home.grid.drawnTemplate
import org.cobogos.home.grid.lineLimit
import org.cobogos.home.grid.mosaicOf
import org.cobogos.home.grid.nextSize
import org.cobogos.home.grid.rowLimit
import org.cobogos.home.grid.units
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileSize
import org.cobogos.tiles.TileSize.Large
import org.cobogos.tiles.TileSize.Medium
import org.cobogos.tiles.TileSize.Small
import org.cobogos.tiles.TileSize.Wide
import org.cobogos.tiles.TileTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TileGridTest {
    private fun id(name: String) = TileId(name, "Main")
    private fun grid(vararg names: String) = TileGridState(names.map { PinnedTile(id(it)) })
    private val TileGridState.names get() = tiles.map { it.id.packageName }

    @Test
    fun `a small tile moves up into a gap an earlier tile left`() {
        assertEquals(
            listOf(Cell(0, 0, 2, 2), Cell(0, 2, 4, 2), Cell(2, 0, 1, 1), Cell(3, 0, 1, 1), Cell(2, 1, 1, 1)),
            mosaicOf(listOf(Medium, Wide, Small, Small, Small), 4).cells,
        )
    }

    @Test
    fun `whatever the tiles, none overlap, none leave the grid, and none could sit higher`() {
        val random = Random(8)
        repeat(200) {
            val units = listOf(4, 6).random(random)
            val mosaic = mosaicOf(List(random.nextInt(1, 25)) { TileSize.entries.random(random) }, units)
            mosaic.cells.forEachIndexed { index, cell ->
                assertTrue(cell.column >= 0 && cell.right <= units)
                val before = mosaic.cells.take(index)
                assertTrue(before.none { it.overlaps(cell) })
                for (row in 0 until cell.row) for (column in 0..units - cell.across) {
                    assertTrue(before.any { it.overlaps(cell.copy(column = column, row = row)) })
                }
            }
        }
    }

    @Test
    fun `an empty grid has no rows`() = assertEquals(0, mosaicOf(emptyList(), 4).rows)

    @Test
    fun `a dragged tile takes the place of the one it passes, both ways`() {
        assertEquals(listOf("b", "c", "a"), grid("a", "b", "c").move(id("a"), id("c")).names)
        assertEquals(listOf("c", "a", "b"), grid("a", "b", "c").move(id("c"), id("a")).names)
        assertEquals(listOf("a", "b"), grid("a", "b").move(id("a"), id("gone")).names)
    }

    @Test
    fun `an app is pinned once, as a small tile at the end`() {
        val state = grid("a").pin(id("b")).pin(id("b"))
        assertEquals(listOf("a", "b"), state.names)
        assertEquals(Small, state[id("b")]?.size)
        assertFalse(state.unpin(id("b")).isPinned(id("b")))
    }

    @Test
    fun `an app removed from the phone leaves the grid`() =
        assertEquals(listOf("a", "c"), grid("a", "b", "c").keepOnly { it.packageName != "b" }.names)

    @Test
    fun `the arrangement is read back as it was saved`() {
        val state = TileGridState(listOf(
            PinnedTile(id("a"), Large, Accent.Mare, "note", static = true, hidesContent = true),
            PinnedTile(TileId("b", "Main", user = 10, tile = "ana")),
        ))
        assertEquals(state, TileGridState.fromJson(state.toJson()))
    }

    @Test
    fun `what cannot be read is not a grid`() {
        for (text in listOf(null, "", "nonsense", "{}", """{"tiles":[{}]}""")) assertNull(TileGridState.fromJson(text))
        val unknown = """{"tiles":[{"package":"a","activity":"b","size":"Huge","color":"Neon"}]}"""
        assertEquals(PinnedTile(TileId("a", "b")), TileGridState.fromJson(unknown)?.tiles?.single())
    }

    @Test
    fun `resizing goes through the sizes the content accepts`() {
        fun sizes(content: TileContent, from: TileSize, density: GridDensity = GridDensity.Four) =
            generateSequence(PinnedTile(id("a"), from)) { it.copy(size = nextSize(it, content, density)) }.drop(1).take(4).map { it.size }.toList()
        assertEquals(listOf(Medium, Wide, Large, Small), sizes(TileContent.Icon, Small))
        assertEquals(listOf(Large, Wide, Large, Wide), sizes(TileContent.Rows(emptyList()), Wide))
        assertEquals(listOf(Wide, Medium, Wide, Medium), sizes(TileContent.Value("1", ""), Medium, GridDensity.Six))
        assertEquals(Small, nextSize(PinnedTile(id("a"), Large, static = true), TileContent.Rows(emptyList()), GridDensity.Four))
    }

    @Test
    fun `content without a form for the size of its tile shows the icon`() {
        fun drawn(content: TileContent, size: TileSize, density: GridDensity = GridDensity.Four, static: Boolean = false) =
            drawnTemplate(PinnedTile(id("a"), size, static = static), content, density)
        assertEquals(TileTemplate.Icon, drawn(TileContent.Text(listOf("x")), Small))
        assertEquals(TileTemplate.Text, drawn(TileContent.Text(listOf("x")), Medium))
        assertEquals(TileTemplate.Icon, drawn(TileContent.Text(listOf("x")), Medium, static = true))
        assertEquals(TileTemplate.Icon, drawn(TileContent.Count(0), Small))
        assertEquals(TileTemplate.Value, drawn(TileContent.Value("1", ""), Small))
        assertEquals(TileTemplate.Icon, drawn(TileContent.Value("1", ""), Small, GridDensity.Six))
    }

    @Test
    fun `at six units across every limit drops by one`() {
        assertEquals(listOf(0, 2, 3, 5), TileSize.entries.map { lineLimit(it, GridDensity.Four) })
        assertEquals(listOf(0, 1, 2, 4), TileSize.entries.map { lineLimit(it, GridDensity.Six) })
        assertEquals(listOf(2, 5, 1, 4), GridDensity.entries.flatMap { density -> listOf(Wide, Large).map { rowLimit(it, density) } })
        assertEquals(listOf(0, 1, 3, 3), TileSize.entries.map { actionLimit(TileTemplate.Media, it, GridDensity.Four) })
        assertEquals(listOf(0, 1, 2, 3), TileSize.entries.map { actionLimit(TileTemplate.Media, it, GridDensity.Six) })
        assertEquals(listOf(0, 0, 1), listOf(Small, Medium, Wide).map { actionLimit(TileTemplate.Progress, it, GridDensity.Six) })
        assertEquals(listOf(4, 6), GridDensity.entries.map { it.units })
    }
}
