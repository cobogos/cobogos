package org.cobogos.tiles

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Tells an app that the user started or stopped seeing one of its Tiles. An app that does work only for
 * its Tile, as asking a server now and then, starts and stops it here. It is declared in the manifest,
 * exported, with the action [TileContract.ACTION_SEEN].
 */
abstract class TileReceiver : BroadcastReceiver() {
    /** [tile] is null for the app's own Tile. When [seen], the Tile shows nothing of the app until it publishes. */
    abstract fun onSeen(context: Context, tile: String?, seen: Boolean)

    final override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TileContract.ACTION_SEEN) return
        val tile = intent.getStringExtra(TileContract.KEY_TILE)
        // Any app could send this, so what counts is what the system answers.
        onSeen(context, tile, Tiles(context).isSeen(tile))
    }
}
