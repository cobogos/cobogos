package org.cobogos.tiles

import android.app.PendingIntent
import android.graphics.Bitmap

/** The sizes a Tile can take. The user chooses among those the content accepts. */
enum class TileSize { Small, Medium, Wide, Large }

/** The closed set of layouts in which the system draws a Tile. Templates are only ever added. */
enum class TileTemplate(val since: Int, val maxActions: Int, vararg sizes: TileSize) {
    Icon(1, 0, TileSize.Small, TileSize.Medium, TileSize.Wide, TileSize.Large),
    Count(1, 0, TileSize.Small, TileSize.Medium, TileSize.Wide),
    Text(1, 0, TileSize.Medium, TileSize.Wide, TileSize.Large),
    Value(1, 1, TileSize.Small, TileSize.Medium, TileSize.Wide),
    Image(1, 0, TileSize.Small, TileSize.Medium, TileSize.Wide, TileSize.Large),
    Media(1, 3, TileSize.Medium, TileSize.Wide, TileSize.Large),
    Progress(1, 2, TileSize.Medium, TileSize.Wide),
    List(1, 0, TileSize.Wide, TileSize.Large),
    ;

    val sizes: Set<TileSize> = sizes.toSet()
}

/** The icons a Tile Action can carry. The system draws them. */
enum class TileActionIcon { Play, Pause, Previous, Next }

/** Something to tap inside a Tile. The system draws it, in a fixed place, and sends [intent] when it is tapped. */
data class TileAction(val label: String, val intent: PendingIntent?, val icon: TileActionIcon? = null)

data class TileRow(val title: String, val detail: String)

/**
 * What a Tile shows: data for one Tile Template. An app says what there is to show, and the system
 * draws it, so there are no colors, sizes, or type here.
 */
sealed interface TileContent {
    val template: TileTemplate

    /** What the Tile can be asked to do. Those over the limit of its template are not drawn. */
    val actions: List<TileAction> get() = emptyList()

    /** The app's icon and its name. */
    data object Icon : TileContent {
        override val template get() = TileTemplate.Icon
    }

    data class Count(val count: Int) : TileContent {
        override val template get() = TileTemplate.Count
    }

    /** Lines of text, the newest first. The Tile turns over to show those that do not fit. */
    data class Text(val lines: List<String>, val count: Int = 0) : TileContent {
        override val template get() = TileTemplate.Text
    }

    /** One large value and a short label. With [endsAt], the system counts down to that time by itself. */
    data class Value(val value: String, val label: String, val endsAt: Long? = null, val action: TileAction? = null) : TileContent {
        override val template get() = TileTemplate.Value
        override val actions get() = listOfNotNull(action)
    }

    data class Image(val image: Bitmap, val caption: String? = null) : TileContent {
        override val template get() = TileTemplate.Image
    }

    data class Media(
        val title: String,
        val artist: String,
        val artwork: Bitmap? = null,
        val playing: Boolean = false,
        override val actions: List<TileAction> = emptyList(),
    ) : TileContent {
        override val template get() = TileTemplate.Media
    }

    /** Something under way. [progress] goes from 0 to 1. */
    data class Progress(
        val label: String,
        val step: String,
        val progress: Float,
        override val actions: List<TileAction> = emptyList(),
    ) : TileContent {
        override val template get() = TileTemplate.Progress
    }

    data class Rows(val rows: List<TileRow>) : TileContent {
        override val template get() = TileTemplate.List
    }
}
