package org.cobogos.home

import kotlin.random.Random
import org.cobogos.home.grid.Cell
import org.cobogos.home.grid.Layout
import org.cobogos.home.grid.PinnedTile
import org.cobogos.home.grid.Spot
import org.cobogos.home.grid.TileGridState
import org.cobogos.home.grid.TileId
import org.cobogos.home.grid.dropped
import org.cobogos.home.grid.layoutOf
import org.cobogos.home.grid.mosaicOf
import org.cobogos.home.grid.nearest
import org.cobogos.home.grid.resized
import org.cobogos.home.grid.rows
import org.cobogos.home.grid.spot
import org.cobogos.home.grid.withoutEmptyRows
import org.cobogos.tiles.TileSize
import org.cobogos.tiles.TileSize.Large
import org.cobogos.tiles.TileSize.Medium
import org.cobogos.tiles.TileSize.Small
import org.cobogos.tiles.TileSize.Wide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementTest {
    private fun id(name: String) = TileId(name, "Main")
    private fun tile(name: String, size: TileSize, column: Int, row: Int) = PinnedTile(id(name), size, spots = mapOf(4 to Spot(column, row)))
    private fun grid(vararg tiles: PinnedTile) = TileGridState(tiles.toList())
    private fun TileGridState.drop(name: String, column: Int, row: Int) =
        place(layoutOf(tiles, 4).dropped(id(name), Spot(column, row), 4).withoutEmptyRows().mapValues { it.value.spot }, 4)
    private fun TileGridState.at(units: Int = 4) = layoutOf(tiles, units).entries.associate { it.key.packageName to (it.value.column to it.value.row) }

    @Test
    fun `a grid nobody arranged is the mosaic it always was`() {
        val sizes = listOf(Medium, Wide, Small, Small, Small)
        val tiles = sizes.mapIndexed { index, size -> PinnedTile(id("$index"), size) }
        assertEquals(mosaicOf(sizes, 4).cells, layoutOf(tiles, 4).let { layout -> tiles.map { layout[it.id] } })
    }

    @Test
    fun `a tile stays where it is dropped, and nobody else moves`() {
        val grid = grid(tile("a", Medium, 0, 0), tile("b", Small, 2, 0), tile("c", Small, 3, 0))
        assertEquals(mapOf("a" to (0 to 0), "c" to (3 to 0), "b" to (2 to 1)), grid.drop("b", 2, 1).at())
    }

    @Test
    fun `tiles that fit in the place it left trade with it`() {
        val grid = grid(tile("a", Medium, 0, 0), tile("b", Medium, 2, 0), tile("c", Small, 0, 2), tile("d", Small, 1, 3))
        assertEquals(mapOf("b" to (0 to 0), "a" to (2 to 0), "c" to (0 to 2), "d" to (1 to 3)), grid.drop("a", 2, 0).at())
        assertEquals(mapOf("c" to (0 to 0), "b" to (2 to 0), "d" to (1 to 1), "a" to (0 to 2)), grid.drop("a", 0, 2).at())
    }

    @Test
    fun `tiles that do not fit there go down, and only as far as they must`() {
        val grid = grid(tile("a", Small, 0, 0), tile("z", Small, 3, 0), tile("b", Medium, 0, 1), tile("c", Medium, 2, 1), tile("d", Small, 0, 3))
        assertEquals(mapOf("z" to (3 to 0), "a" to (0 to 1), "c" to (2 to 1), "b" to (0 to 2), "d" to (0 to 4)), grid.drop("a", 0, 1).at())
    }

    @Test
    fun `a row with nothing in it goes away`() {
        val grid = grid(tile("a", Small, 0, 0), tile("b", Wide, 0, 1), tile("c", Small, 2, 3))
        assertEquals(mapOf("b" to (0 to 0), "a" to (0 to 2), "c" to (2 to 2)), grid.drop("a", 0, 3).at())
    }

    @Test
    fun `no tile can be taken far below the others, nor out of the grid`() {
        val layout = layoutOf(grid(tile("a", Medium, 0, 0), tile("b", Small, 2, 0)).tiles, 4)
        assertEquals(Spot(0, 1), layout.nearest(id("a"), -3f, 40f, 4))
        assertEquals(Spot(3, 2), layout.nearest(id("b"), 9f, 40f, 4))
    }

    @Test
    fun `a tile half over another trades with it, and goes between two only when taken there`() {
        val column = (0..3).map { tile("$it", Medium, 0, it * 2) } + tile("a", Medium, 2, 2)
        val layout = layoutOf(column, 4)
        fun aim(down: Float, current: Spot? = null) = layout.nearest(id("a"), 0.2f, down, 4, current).row
        assertEquals(listOf(2, 2, 2, 3, 4, 4), listOf(1.6f, 2f, 2.6f, 3f, 3.4f, 4.3f).map { aim(it) })
        assertEquals("a finger between two places does not flicker", listOf(2, 4), listOf(2, 4).map { aim(if (it == 2) 2.8f else 3.2f, Spot(0, it)) })
    }

    @Test
    fun `tiles under the one dropped go to the nearest room, on the other side too, before going down`() {
        // The one at the left moves over two small ones and half a row: they take the room it left.
        val grid = grid(tile("big", Medium, 0, 0), tile("x", Small, 2, 1), tile("y", Small, 3, 1), tile("w", Wide, 0, 2))
        assertEquals(mapOf("big" to (2 to 0), "x" to (0 to 1), "y" to (1 to 1), "w" to (0 to 2)), grid.drop("big", 2, 0).at())
        // One row down, over its own place: what was under it goes above.
        val column = grid(tile("big", Medium, 0, 0), tile("m", Medium, 2, 0), tile("x", Small, 0, 2), tile("y", Small, 1, 2), tile("n", Medium, 2, 2))
        assertEquals(mapOf("x" to (0 to 0), "y" to (1 to 0), "m" to (2 to 0), "big" to (0 to 1), "n" to (2 to 2)), column.drop("big", 0, 1).at())
    }

    @Test
    fun `two medium tiles go to the other side of a large one that takes their place, and come back`() {
        // From a video of the maintainer, six wide: the large one moves over both, and over part of where it was.
        fun at(name: String, size: TileSize, column: Int, row: Int) = PinnedTile(id(name), size, spots = mapOf(6 to Spot(column, row)))
        val start = TileGridState(listOf(at("top", Wide, 0, 0), at("one", Medium, 0, 2), at("two", Medium, 0, 4), at("large", Large, 2, 2)))
        fun TileGridState.take(column: Int) = place(layoutOf(tiles, 6).dropped(id("large"), Spot(column, 2), 6).withoutEmptyRows().mapValues { it.value.spot }, 6)
        val there = start.take(0)
        assertEquals(mapOf("top" to (0 to 0), "large" to (0 to 2), "one" to (4 to 2), "two" to (4 to 4)), there.at(6))
        assertEquals(start.at(6), there.take(2).at(6))
    }

    @Test
    fun `a tile from far away sends nobody to where it came from`() {
        val grid = grid(tile("a", Small, 0, 0), tile("b", Wide, 0, 1), tile("c", Small, 0, 3), tile("d", Small, 1, 3))
        assertEquals(mapOf("a" to (1 to 0), "b" to (0 to 1), "c" to (0 to 3), "d" to (1 to 3)), grid.drop("a", 1, 0).at())
        assertEquals(mapOf("b" to (0 to 0), "a" to (0 to 2), "d" to (1 to 2), "c" to (2 to 2)), grid.drop("a", 0, 3).at())
    }

    @Test
    fun `at six across, a wide tile goes between two pairs of small ones, and only if aimed there`() {
        fun at(name: String, size: TileSize, column: Int, row: Int) = PinnedTile(id(name), size, spots = mapOf(6 to Spot(column, row)))
        val start = layoutOf(listOf(at("a", Small, 0, 0), at("b", Small, 0, 1), at("w", Wide, 2, 0), at("c", Small, 0, 2), at("d", Small, 1, 2)), 6)
        assertEquals(Spot(1, 0), start.nearest(id("w"), 1.1f, 0f, 6))
        assertEquals("rather aligned", Spot(2, 0), start.nearest(id("w"), 1.6f, 0f, 6))
        val done = start.dropped(id("w"), Spot(1, 0), 6).withoutEmptyRows()
            .dropped(id("c"), Spot(5, 0), 6).withoutEmptyRows().dropped(id("d"), Spot(5, 1), 6).withoutEmptyRows()
        assertEquals(mapOf(id("a") to Spot(0, 0), id("w") to Spot(1, 0), id("c") to Spot(5, 0), id("b") to Spot(0, 1), id("d") to Spot(5, 1)), done.mapValues { it.value.spot })
        assertEquals("and grows where it is", Spot(1, 0), done.resized(id("w"), Large, 6).getValue(id("w")).spot)
    }

    @Test
    fun `unpinning leaves the gap, and pinning goes to the end and not into it`() {
        val grid = grid(tile("a", Small, 0, 0), tile("b", Small, 1, 0), tile("c", Small, 2, 0), tile("d", Wide, 0, 1))
        val without = grid.unpin(id("b"), 4)
        assertEquals(mapOf("a" to (0 to 0), "c" to (2 to 0), "d" to (0 to 1)), without.at())
        assertEquals(0 to 3, without.pin(id("e"), 4).at()["e"])
    }

    @Test
    fun `a tile that goes through its sizes and back moves nobody`() {
        val start = grid(tile("a", Small, 0, 0), tile("b", Small, 3, 0), tile("c", Medium, 2, 1))
        val sizes = listOf(Medium, Wide, Large, Small)
        val end = sizes.fold(start) { grid, size -> grid.resize(id("b"), size, 4, start) }
        assertEquals(start.at(), end.at())
        val medium = start.resize(id("b"), Medium, 4)
        assertEquals("it does not leave the grid, and the one below goes down", mapOf("a" to (0 to 0), "b" to (2 to 0), "c" to (2 to 2)), medium.at())
    }

    @Test
    fun `each width keeps its own arrangement`() {
        val grid = grid(tile("a", Small, 0, 0), tile("b", Small, 1, 0))
        val six = grid.place(mapOf(id("b") to Spot(0, 0), id("a") to Spot(5, 0)), 6)
        assertEquals(mapOf("b" to (0 to 0), "a" to (5 to 0)), six.at(6))
        assertEquals(mapOf("a" to (0 to 0), "b" to (1 to 0)), six.at(4))
    }

    @Test
    fun `whatever is dropped wherever, none overlap, none leave the grid, no row is empty, and letting go in place changes nothing`() {
        val random = Random(8)
        repeat(300) {
            val units = listOf(4, 6).random(random)
            var tiles = List(random.nextInt(1, 20)) { PinnedTile(id("$it"), TileSize.entries.random(random)) }
            repeat(6) {
                val layout = layoutOf(tiles, units)
                val id = tiles.random(random).id
                assertEquals(layout, layout.dropped(id, layout.getValue(id).spot, units).withoutEmptyRows())
                val spot = layout.nearest(id, random.nextFloat() * units, random.nextFloat() * (layout.rows + 3), units)
                val during = layout.dropped(id, spot, units)
                assertEquals("it lands where it was aimed", spot, during.getValue(id).spot)
                val after = during.withoutEmptyRows()
                check(after, units, tiles.size)
                tiles = TileGridState(tiles).place(after.mapValues { it.value.spot }, units).tiles
                assertEquals("and is read back the same", after, layoutOf(tiles, units))
            }
        }
    }

    private fun check(layout: Layout, units: Int, count: Int) {
        val cells: List<Cell> = layout.values.toList()
        assertEquals(count, cells.size)
        assertTrue(cells.all { it.column >= 0 && it.right <= units && it.row >= 0 })
        cells.forEachIndexed { index, cell -> assertTrue(cells.drop(index + 1).none(cell::overlaps)) }
        assertTrue((0 until layout.rows).all { row -> cells.any { row in it.row until it.bottom } })
    }
}
