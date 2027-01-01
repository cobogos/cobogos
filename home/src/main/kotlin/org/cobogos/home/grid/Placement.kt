package org.cobogos.home.grid

import kotlin.math.roundToInt
import org.cobogos.tiles.TileSize

/** Where the user left a Tile, in units from the top left. */
data class Spot(val column: Int, val row: Int)

/** Where every Tile is, in reading order. The rules are in docs/brise/tile-grid.md. */
typealias Layout = Map<TileId, Cell>

val Cell.spot get() = Spot(column, row)
val Layout.rows: Int get() = values.maxOfOrNull { it.bottom } ?: 0

private val readingOrder = compareBy<Map.Entry<TileId, Cell>>({ it.value.row }, { it.value.column })
private fun Layout.inReadingOrder(): Layout = entries.sortedWith(readingOrder).associate { it.toPair() }

/** A Tile wider than a Small one starts at every other column, so that no strip too narrow for it is left beside it. */
private fun columnFor(column: Int, size: TileSize, units: Int) = (if (size.across > 1) column / 2 * 2 else column).coerceIn(0, units - size.across)

/**
 * The layout of a grid [units] wide. A Tile is where the user left it. A grid nobody has arranged at
 * this width is a mosaic without gaps, and a Tile with no place of its own goes after the others.
 */
fun layoutOf(tiles: List<PinnedTile>, units: Int): Layout {
    if (tiles.none { units in it.spots }) return tiles.map { it.id }.zip(mosaicOf(tiles.map { it.size }, units).cells).toMap().inReadingOrder()
    val (placed, loose) = tiles.partition { units in it.spots }
    var layout = placed.associate { tile ->
        val spot = tile.spots.getValue(units)
        tile.id to Cell(spot.column.coerceIn(0, units - tile.size.across), spot.row.coerceAtLeast(0), tile.size.across, tile.size.down)
    }.inReadingOrder().settled().withoutEmptyRows()
    loose.forEach { layout = layout + (it.id to layout.nextPlace(it.size, units)) }
    return layout.inReadingOrder()
}

/** Each Tile goes down until it is clear of the ones before it, and no further. */
private fun Layout.settled(): Layout {
    val done = LinkedHashMap<TileId, Cell>()
    for ((id, wanted) in this) {
        var cell = wanted
        while (true) cell = cell.copy(row = done.values.filter { it.overlaps(cell) }.maxOfOrNull { it.bottom } ?: break)
        done[id] = cell
    }
    return done
}

/** The first free place beside the lowest Tile or below it. */
private fun Layout.nextPlace(size: TileSize, units: Int): Cell {
    val from = values.maxByOrNull { it.bottom }?.row ?: 0
    return generateSequence(from) { it + 1 }
        .flatMap { row -> (0..units - size.across step if (size.across > 1) 2 else 1).asSequence().map { Cell(it, row, size.across, size.down) } }
        .first { cell -> values.none(cell::overlaps) }
}

/** A row with nothing in it goes away, which is also why no Tile can be left far below the others. */
fun Layout.withoutEmptyRows(): Layout {
    val used = BooleanArray(rows).also { used -> values.forEach { used.fill(true, it.row, it.bottom) } }
    val above = IntArray(rows + 1).also { above -> used.forEachIndexed { row, isUsed -> above[row + 1] = above[row] + if (isUsed) 0 else 1 } }
    return mapValues { (_, cell) -> cell.copy(row = cell.row - above[cell.row]) }
}

/** The place nearest to where a dragged Tile is, its top left corner [across] and [down] units into the grid. */
fun Layout.nearest(id: TileId, across: Float, down: Float, units: Int): Spot {
    val cell = getValue(id)
    val step = if (cell.across > 1) 2 else 1
    val lowest = (this - id).rows
    return Spot(((across / step).roundToInt() * step).coerceIn(0, units - cell.across), down.roundToInt().coerceIn(0, lowest))
}

/**
 * What the grid becomes with a Tile dropped at [spot]. Nobody moves but the Tiles under it. They take
 * the place it left if they fit there as they are, and otherwise go down, only as far as they must.
 */
fun Layout.dropped(id: TileId, spot: Spot): Layout {
    val from = this[id] ?: return this
    val to = from.copy(column = spot.column, row = spot.row)
    val others = this - id
    val under = others.filterValues(to::overlaps)
    if (!from.overlaps(to) && under.values.all { it.column >= to.column && it.right <= to.right && it.row >= to.row && it.bottom <= to.bottom }) {
        val traded = under.mapValues { (_, cell) -> cell.copy(column = cell.column - to.column + from.column, row = cell.row - to.row + from.row) }
        return (others + traded + (id to to)).inReadingOrder()
    }
    return (mapOf(id to to) + others.inReadingOrder()).settled().inReadingOrder()
}

/** What the grid becomes with a Tile of another size in the same place. It never leaves the grid, and the others go down if they must. */
internal fun Layout.resized(id: TileId, size: TileSize, units: Int): Layout {
    val cell = this[id] ?: return this
    val grown = Cell(columnFor(cell.column, size, units), cell.row, size.across, size.down)
    return (mapOf(id to grown) + (this - id)).settled().withoutEmptyRows().inReadingOrder()
}
