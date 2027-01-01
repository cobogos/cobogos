package org.cobogos.home.tiles

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import org.cobogos.home.HomeApplication
import org.cobogos.tiles.TileContract
import org.cobogos.tiles.TileResult
import org.cobogos.tiles.tileContentFrom

/**
 * The door of the tile API. Any app may call it, and an app can only ever change its own Tiles: who
 * is calling is taken from the system, never from what the call says.
 */
class TileProvider : ContentProvider() {
    override fun onCreate() = true

    private val store get() = (context!!.applicationContext as HomeApplication).tiles

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val caller = callingPackage ?: return answer(TileResult.Refused)
        val key = TileKey(caller, arg?.take(MOST_NAME))
        return when (method) {
            TileContract.METHOD_VERSION -> Bundle().apply { putInt(TileContract.KEY_VERSION, TileContract.VERSION) }
            TileContract.METHOD_SEEN -> Bundle().apply { putBoolean(TileContract.KEY_SEEN, store.isSeen(key)) }
            TileContract.METHOD_PUBLISH -> {
                // Answered before the content is opened: what nobody sees costs nothing.
                if (!store.isSeen(key)) return answer(store.unseen(key))
                val content = tileContentFrom(extras?.getBundle(TileContract.KEY_CONTENT))
                answer(if (content == null) TileResult.Refused else store.publish(key, content))
            }
            TileContract.METHOD_CLEAR -> {
                store.clear(key)
                answer(TileResult.Shown)
            }
            TileContract.METHOD_OFFER -> answer(offer(key, extras))
            else -> answer(TileResult.Unsupported)
        }
    }

    private fun offer(key: TileKey, extras: Bundle?): TileResult {
        val name = extras?.getString(TileContract.KEY_NAME)?.take(MOST_NAME)
        val intent = try {
            extras?.getParcelable(TileContract.KEY_INTENT, Intent::class.java)
        } catch (_: RuntimeException) {
            null
        }
        if (key.tile == null || name.isNullOrBlank() || intent == null) return TileResult.Refused
        // Home starts it, with Home's rights. So it may only lead into the app that offered it, and lend nothing.
        val open = Intent(intent.action).setPackage(key.packageName).setData(intent.data).addCategory(Intent.CATEGORY_DEFAULT)
        intent.component?.let { if (it.packageName != key.packageName) return TileResult.Refused; open.component = it }
        intent.extras?.let { extra -> try { open.putExtras(extra) } catch (_: RuntimeException) { return TileResult.Refused } }
        store.offer(Offer(key, name, open))
        return TileResult.Shown
    }

    private fun answer(result: TileResult) = Bundle().apply { putString(TileContract.KEY_RESULT, result.name) }

    // Tiles are only reached through call().
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?) = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    private companion object {
        const val MOST_NAME = 100
    }
}
