package org.cobogos.tiles

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle

/** The contract with the tile service. An app has no need of it: it uses [Tiles]. */
object TileContract {
    const val AUTHORITY = "org.cobogos.tiles"
    const val VERSION = 1
    const val METHOD_VERSION = "version"
    const val METHOD_PUBLISH = "publish"
    const val METHOD_CLEAR = "clear"
    const val METHOD_OFFER = "offer"
    const val METHOD_SEEN = "seen"
    const val KEY_VERSION = "version"
    const val KEY_CONTENT = "content"
    const val KEY_RESULT = "result"
    const val KEY_NAME = "name"
    const val KEY_INTENT = "intent"
    const val KEY_SEEN = "seen"
    const val KEY_TILE = "tile"

    /** Sent to an app when the user starts or stops seeing what it publishes. [TileReceiver] takes it. */
    const val ACTION_SEEN = "org.cobogos.tiles.SEEN"

    /** In an app's manifest, as meta-data of the application: the system then derives no Tile content from it. */
    const val META_NO_DERIVED = "org.cobogos.tiles.NO_DERIVED"

    val uri: Uri get() = Uri.Builder().scheme(ContentResolver.SCHEME_CONTENT).authority(AUTHORITY).build()
}

enum class TileResult {
    /** The system has the content and shows it. */
    Shown,

    /** The app published too often. The system keeps the newest content and shows it when the wait is over. */
    Delayed,

    /** This is not CobogOS, or it is older than the template. Nothing happened. */
    Unsupported,

    /** The content could not be understood, or there is no such Tile. */
    Refused,

    /** The user has no such Tile on the Tile Grid, or made it static. Nothing was kept: an app can stop its work for the Tile. */
    Unseen,
}

/**
 * How an app says what its Tile shows. On a system without Tiles every call returns at once and does
 * nothing, so an app needs no check of its own.
 */
class Tiles(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    /** The version of the tile API the running system understands, or 0 where there are no Tiles. */
    val version: Int get() = call(TileContract.METHOD_VERSION)?.getInt(TileContract.KEY_VERSION) ?: 0

    fun supports(template: TileTemplate): Boolean = version >= template.since

    /**
     * Whether what the app publishes is seen: the user has the Tile on the Tile Grid, and has not made it
     * static. While it is not, work done only for the Tile is work for nobody. [TileReceiver] hears of the change.
     */
    fun isSeen(tile: String? = null): Boolean = call(TileContract.METHOD_SEEN, tile)?.getBoolean(TileContract.KEY_SEEN) ?: false

    /** Shows [content] on the app's own Tile, or on the Secondary Tile named by [tile]. */
    fun publish(content: TileContent, tile: String? = null): TileResult =
        result(call(TileContract.METHOD_PUBLISH, tile, Bundle().apply { putBundle(TileContract.KEY_CONTENT, content.toBundle()) }))

    /** Takes the app's content away. The Tile goes back to what the system derives, or to the icon. */
    fun clear(tile: String? = null): TileResult = result(call(TileContract.METHOD_CLEAR, tile))

    /** Offers a Tile for a destination inside the app. The user decides whether to pin it. */
    fun offer(tile: String, name: String, open: Intent): TileResult =
        result(call(TileContract.METHOD_OFFER, tile, Bundle().apply {
            putString(TileContract.KEY_NAME, name.take(TILE_TEXT_LIMIT))
            putParcelable(TileContract.KEY_INTENT, open)
        }))

    private fun result(answer: Bundle?) =
        TileResult.entries.find { it.name == answer?.getString(TileContract.KEY_RESULT) } ?: TileResult.Unsupported

    private fun call(method: String, tile: String? = null, extras: Bundle? = null): Bundle? = try {
        resolver.call(TileContract.uri, method, tile, extras)
    } catch (_: IllegalArgumentException) {
        null // No tile service here.
    } catch (_: SecurityException) {
        null
    }
}
