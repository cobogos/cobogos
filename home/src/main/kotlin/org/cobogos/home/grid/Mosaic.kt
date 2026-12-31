package org.cobogos.home.grid

import org.cobogos.tiles.TileSize

/** The width and height of a Tile Size, in units of a Small tile. */
val TileSize.across: Int get() = when (this) {
    TileSize.Small -> 1
    TileSize.Medium -> 2
    TileSize.Wide, TileSize.Large -> 4
}
val TileSize.down: Int get() = when (this) {
    TileSize.Small -> 1
    TileSize.Medium, TileSize.Wide -> 2
    TileSize.Large -> 4
}

/** Where a Tile sits, in units from the top left. */
data class Cell(val column: Int, val row: Int, val across: Int, val down: Int) {
    val right get() = column + across
    val bottom get() = row + down

    fun overlaps(other: Cell) = column < other.right && other.column < right && row < other.bottom && other.row < bottom
}

data class Mosaic(val cells: List<Cell>, val units: Int) {
    val rows: Int get() = cells.maxOfOrNull { it.bottom } ?: 0
}

/**
 * Places Tiles in their order. Each takes the first place it fits in, reading from the top left, so
 * a later, smaller Tile moves up into a gap that an earlier one left.
 */
fun mosaicOf(sizes: List<TileSize>, units: Int): Mosaic {
    require(units >= TileSize.entries.maxOf { it.across }) { "a grid $units units wide does not hold every Tile Size" }
    val taken = ArrayList<BooleanArray>()
    fun row(index: Int): BooleanArray {
        while (taken.size <= index) taken += BooleanArray(units)
        return taken[index]
    }
    fun isFree(column: Int, top: Int, size: TileSize) =
        (top until top + size.down).all { y -> val line = row(y); (column until column + size.across).none { line[it] } }

    val cells = sizes.map { size ->
        val (column, top) = generateSequence(0) { it + 1 }
            .flatMap { top -> (0..units - size.across).asSequence().map { it to top } }
            .first { (column, top) -> isFree(column, top, size) }
        for (y in top until top + size.down) row(y).fill(true, column, column + size.across)
        Cell(column, top, size.across, size.down)
    }
    return Mosaic(cells, units)
}

/** Moves one item to where another is. The rest keep their order. */
fun <T> List<T>.moved(from: Int, to: Int): List<T> = toMutableList().apply { add(to, removeAt(from)) }
