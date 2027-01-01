package org.cobogos.home.grid

import org.cobogos.brise.Accent
import org.cobogos.brise.GridDensity
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileSize
import org.cobogos.tiles.TileTemplate
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** What a Tile stands for: an app of a user, or with [tile] a destination inside it (a Secondary Tile). */
data class TileId(val packageName: String, val activity: String, val user: Long = 0, val tile: String? = null)

/** A Tile as the user arranged it. What it shows is not kept here. */
data class PinnedTile(
    val id: TileId,
    val size: TileSize = TileSize.Small,
    /** Null means the user's Accent. */
    val color: Accent? = null,
    /** The name of a Brise icon the user chose over the app's own. */
    val icon: String? = null,
    /** A plain shortcut, with no live content. */
    val static: Boolean = false,
    /** Live content is there, but its words and numbers are not shown. */
    val hidesContent: Boolean = false,
    /** Where the user left it, by how many units across the grid had. */
    val spots: Map<Int, Spot> = emptyMap(),
)

val GridDensity.units: Int get() = when (this) {
    GridDensity.Four -> 4
    GridDensity.Six -> 6
}

/** The template a Tile is drawn in. It falls back to Icon where the content has no form for the Tile's size. */
fun drawnTemplate(tile: PinnedTile, content: TileContent, density: GridDensity): TileTemplate = when {
    tile.static -> TileTemplate.Icon
    tile.size !in sizesFor(content.template, density) -> TileTemplate.Icon
    content is TileContent.Count && content.count == 0 -> TileTemplate.Icon
    else -> content.template
}

/** The sizes a template can be drawn in. At six units across, a Small tile is too small for a value. */
fun sizesFor(template: TileTemplate, density: GridDensity): Set<TileSize> =
    if (template == TileTemplate.Value && density == GridDensity.Six) template.sizes - TileSize.Small else template.sizes

/** The size after this one when the user taps Resize, among those the content can be drawn in. */
fun nextSize(tile: PinnedTile, content: TileContent, density: GridDensity): TileSize {
    val allowed = sizesFor(if (tile.static) TileTemplate.Icon else content.template, density).sorted()
    return allowed.firstOrNull { it > tile.size } ?: allowed.first()
}

/** How many lines of text fit, and at six units across, one fewer. */
fun lineLimit(size: TileSize, density: GridDensity): Int {
    val limit = when (size) {
        TileSize.Small -> 0
        TileSize.Medium -> 2
        TileSize.Wide -> 3
        TileSize.Large -> 5
    }
    return (if (density == GridDensity.Six) limit - 1 else limit).coerceAtLeast(0)
}

fun rowLimit(size: TileSize, density: GridDensity): Int {
    val limit = if (size == TileSize.Large) 5 else 2
    return if (density == GridDensity.Six) limit - 1 else limit
}

/** How many Tile Actions fit. A Small tile never has any. */
fun actionLimit(template: TileTemplate, size: TileSize, density: GridDensity): Int = when {
    size == TileSize.Small -> 0
    template == TileTemplate.Media && size == TileSize.Medium -> 1
    template == TileTemplate.Media && size == TileSize.Wide && density == GridDensity.Six -> 2
    // Under the text of a Medium tile at six units across, no target of the right size fits.
    size == TileSize.Medium && density == GridDensity.Six -> 0
    template == TileTemplate.Progress && density == GridDensity.Six -> 1
    else -> template.maxActions
}

/** The user's grid. The order of the Tiles is the one they are read in, and places those with no place of their own. Every change gives a new one. */
data class TileGridState(val tiles: List<PinnedTile> = emptyList()) {
    operator fun get(id: TileId): PinnedTile? = tiles.find { it.id == id }

    fun isPinned(id: TileId) = this[id] != null

    /** Keeps the Tiles of [layout] where it has them, at this width. */
    fun place(layout: Map<TileId, Spot>, units: Int): TileGridState {
        val order = layout.keys.withIndex().associate { it.value to it.index }
        return copy(tiles = tiles.map { tile -> layout[tile.id]?.let { tile.copy(spots = tile.spots + (units to it)) } ?: tile }.sortedBy { order[it.id] ?: Int.MAX_VALUE })
    }

    /** Every Tile stays where it is seen, so that what is done next to one moves no other. */
    private fun settle(units: Int) = place(layoutOf(tiles, units).mapValues { it.value.spot }, units)

    fun pin(id: TileId, units: Int): TileGridState = if (isPinned(id)) this else settle(units).let { it.copy(tiles = it.tiles + PinnedTile(id)) }.settle(units)

    fun unpin(id: TileId, units: Int): TileGridState = settle(units).let { it.copy(tiles = it.tiles.filter { tile -> tile.id != id }) }

    /** With [from], the others start from where they were in it: a Tile that goes through its sizes and back moves nobody. */
    fun resize(id: TileId, size: TileSize, units: Int, from: TileGridState = this): TileGridState {
        val start = if (from.tiles.mapTo(HashSet()) { it.id } == tiles.mapTo(HashSet()) { it.id }) from else this
        val layout = layoutOf(start.tiles, units).resized(id, size, units)
        return change(id) { it.copy(size = size) }.place(layout.mapValues { it.value.spot }, units)
    }

    fun change(id: TileId, change: (PinnedTile) -> PinnedTile): TileGridState = copy(tiles = tiles.map { if (it.id == id) change(it) else it })

    /** Drops the Tiles of apps that are gone. */
    fun keepOnly(exists: (TileId) -> Boolean): TileGridState = copy(tiles = tiles.filter { exists(it.id) })

    fun toJson(): String = JSONObject().put("version", 1).put("tiles", JSONArray(tiles.map { tile ->
        JSONObject()
            .put("package", tile.id.packageName)
            .put("activity", tile.id.activity)
            .put("user", tile.id.user)
            .putOpt("tile", tile.id.tile)
            .put("size", tile.size.name)
            .putOpt("color", tile.color?.name)
            .putOpt("icon", tile.icon)
            .put("static", tile.static)
            .put("hidesContent", tile.hidesContent)
            .put("spots", JSONObject().apply { tile.spots.forEach { (units, spot) -> put("$units", JSONArray(listOf(spot.column, spot.row))) } })
    })).toString()

    companion object {
        /** Null when there is nothing saved, or nothing that can be read. */
        fun fromJson(text: String?): TileGridState? = try {
            val saved = JSONObject(text.orEmpty()).getJSONArray("tiles")
            TileGridState((0 until saved.length()).map { saved.getJSONObject(it) }.map { tile ->
                PinnedTile(
                    TileId(tile.getString("package"), tile.getString("activity"), tile.optLong("user"), tile.optString("tile").ifEmpty { null }),
                    TileSize.entries.find { it.name == tile.optString("size") } ?: TileSize.Small,
                    Accent.entries.find { it.name == tile.optString("color") },
                    tile.optString("icon").ifEmpty { null },
                    tile.optBoolean("static"),
                    tile.optBoolean("hidesContent"),
                    tile.optJSONObject("spots")?.let { spots -> spots.keys().asSequence().associate { it.toInt() to spots.getJSONArray(it).run { Spot(getInt(0), getInt(1)) } } }.orEmpty(),
                )
            }.distinctBy { it.id })
        } catch (_: JSONException) {
            null
        }
    }
}
