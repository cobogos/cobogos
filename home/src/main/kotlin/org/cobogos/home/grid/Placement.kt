package org.cobogos.home.grid

import kotlin.math.floor
import kotlin.math.hypot
import org.cobogos.tiles.TileSize

/** Where the user left a Tile, in units from the top left. */
data class Spot(val column: Int, val row: Int)

/** Where every Tile is, in reading order. The rules are in docs/brise/tile-grid.md. */
typealias Layout = Map<TileId, Cell>

val Cell.spot get() = Spot(column, row)
val Layout.rows: Int get() = values.maxOfOrNull { it.bottom } ?: 0

private val readingOrder = compareBy<Map.Entry<TileId, Cell>>({ it.value.row }, { it.value.column })
private fun Layout.inReadingOrder(): Layout = entries.sortedWith(readingOrder).associate { it.toPair() }

/** Whether a Tile there leaves a strip beside it that only Small ones fit in. The user may want one. The grid never makes one by itself. */
private fun leavesStrip(column: Int, across: Int) = across > 1 && column % 2 == 1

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

/** How much further away, in units, a place may be and still be chosen over one where the others must go down. */
private const val PUSHING = 0.5f

/** How much further away an aligned place may be and still be chosen over one that leaves a strip. */
private const val STRIP = 0.25f

/** How much nearer another place must be to take over from the one already aimed at, so a finger between two does not flicker. */
private const val STAYING = 0.2f

/**
 * The place a dragged Tile is aimed at, its top left corner [across] and [down] units into the grid: the nearest
 * one, but rather one that is free or trades than one that pushes the others down, and rather [current] than another.
 */
fun Layout.nearest(id: TileId, across: Float, down: Float, units: Int, current: Spot? = null): Spot {
    val from = getValue(id)
    val others = this - id
    val (lastColumn, lastRow) = units - from.across to others.rows
    val x = across.coerceIn(0f, lastColumn.toFloat())
    val y = down.coerceIn(0f, lastRow.toFloat())
    val column = floor(x).toInt()
    val row = floor(y).toInt()
    val near = (row - 1..row + 2).flatMap { listOf(Spot(column, it), Spot(column + 1, it)) }
    return near.filter { it.column <= lastColumn && it.row in 0..lastRow }.minBy { spot ->
        val to = from.copy(column = spot.column, row = spot.row)
        val under = others.filterValues(to::overlaps)
        // To land across the edge of another Tile disturbs it as much as to push it down.
        val pushes = !trades(from, to, under.values) && (!under.values.all(to::holds) || others.roomFor(under, from, to, units).size < under.size)
        hypot(spot.column - x, spot.row - y) + (if (pushes) PUSHING else 0f) + (if (leavesStrip(spot.column, from.across)) STRIP else 0f) - (if (spot == current) STAYING else 0f)
    }
}

private fun Cell.holds(other: Cell) = other.column >= column && other.right <= right && other.row >= row && other.bottom <= bottom

/** Whether the Tiles [under] a dropped one fit, as they are, in the place it left, and that place is beside it or right above or below. */
private fun trades(from: Cell, to: Cell, under: Collection<Cell>) =
    !from.overlaps(to) && to.row <= from.bottom && to.bottom >= from.row && under.all(to::holds)

/**
 * Where the Tiles [under] one dropped from [from] to [to] go, the largest first: into the place it left, if they fit
 * in what is free of it, or else to the nearest free place. That is no more rows away than the dropped Tile is tall,
 * or two, and does not make the grid taller. A Tile that finds none is not in the answer.
 */
private fun Layout.roomFor(under: Layout, from: Cell, to: Cell, units: Int): Layout {
    val taken = ((this - under.keys).values + to).toMutableList()
    val (lowest, reach) = maxOf(rows, from.bottom) to maxOf(to.down, 2)
    val found = LinkedHashMap<TileId, Cell>()
    for ((id, cell) in under.entries.sortedByDescending { it.value.across * it.value.down }) {
        val columns = (0..units - cell.across).filter { it == cell.column || !leavesStrip(it, cell.across) }
        val free = (maxOf(0, cell.row - reach)..minOf(lowest - cell.down, cell.row + reach))
            .flatMap { row -> columns.map { cell.copy(column = it, row = row) } }
            .filter { place -> taken.none(place::overlaps) }
        val nearest = free.minWithOrNull(compareBy({ !from.holds(it) }, { hypot((it.column - cell.column).toFloat(), (it.row - cell.row).toFloat()) })) ?: continue
        found[id] = nearest
        taken += nearest
    }
    return found
}

/**
 * What the grid becomes with a Tile dropped at [spot]. Nobody moves but the Tiles under it. They take the place it
 * left if it is near and they fit there as they are. Otherwise each goes into what is free of that place, or to the
 * nearest free one, and only those that find none go down, as far as they must.
 */
fun Layout.dropped(id: TileId, spot: Spot, units: Int): Layout {
    val from = this[id] ?: return this
    val to = from.copy(column = spot.column, row = spot.row)
    val others = this - id
    val under = others.filterValues(to::overlaps)
    if (trades(from, to, under.values)) {
        val traded = under.mapValues { (_, cell) -> cell.copy(column = cell.column - to.column + from.column, row = cell.row - to.row + from.row) }
        return (others + traded + (id to to)).inReadingOrder()
    }
    return (mapOf(id to to) + (others + others.roomFor(under, from, to, units)).inReadingOrder()).settled().inReadingOrder()
}

/** What the grid becomes with a Tile of another size in the same place. It never leaves the grid, and the others go down if they must. */
internal fun Layout.resized(id: TileId, size: TileSize, units: Int): Layout {
    val cell = this[id] ?: return this
    val column = if (size.across == cell.across || !leavesStrip(cell.column, size.across)) cell.column else cell.column - 1
    val grown = Cell(column.coerceIn(0, units - size.across), cell.row, size.across, size.down)
    return (mapOf(id to grown) + (this - id)).settled().withoutEmptyRows().inReadingOrder()
}
