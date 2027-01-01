package org.cobogos.home.tiles

import android.content.Intent
import android.os.Bundle
import android.util.AtomicFile
import android.util.Log
import java.io.File
import java.io.IOException
import java.net.URISyntaxException
import java.security.MessageDigest
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileResult
import org.cobogos.tiles.tileContentFrom
import org.cobogos.tiles.toBundle
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** A Tile of an app: its own, or with [tile] a Secondary Tile. */
data class TileKey(val packageName: String, val tile: String? = null)

/** A destination an app offers for a Tile. */
data class Offer(val key: TileKey, val name: String, val open: Intent)

/**
 * What apps published through the tile API. It is kept on disk, so a Tile still shows its content
 * after the phone restarts and while its app is closed. Actions are not: what they start dies with the phone.
 */
class TileStore(
    private val folder: File,
    private val limit: PublishLimit,
    /** Tells an app that one of its Tiles began or stopped being seen. */
    private val tell: (TileKey, seen: Boolean) -> Unit = { _, _ -> },
    private val later: (delay: Long, action: () -> Unit) -> Unit,
) {
    private val writer = Executors.newSingleThreadExecutor { Thread(it, "tile-store").apply { isDaemon = true } }
    private val waiting = HashMap<TileKey, TileContent>()
    private val contents = MutableStateFlow(load())
    private val offered = MutableStateFlow(loadOffers())

    val published: StateFlow<Map<TileKey, TileContent>> = contents.asStateFlow()
    val offers: StateFlow<Map<TileKey, Offer>> = offered.asStateFlow()

    /** The Tiles that show what their app publishes. Until Home has read its arrangement, any might. */
    @Volatile
    private var seen: Set<TileKey>? = null

    fun isSeen(key: TileKey) = seen?.contains(key) ?: true

    /** The answer for a Tile that is not seen, or that does not exist. */
    fun unseen(key: TileKey) = if (key.tile != null && key !in offered.value) TileResult.Refused else TileResult.Unseen

    /** The user pinned, unpinned, or made static a Tile. What is no longer seen is dropped, so that it does not come back later as if it were new. */
    @Synchronized
    fun watch(now: Set<TileKey>) {
        val before = seen
        seen = now
        (contents.value.keys + waiting.keys).filterNot(now::contains).forEach(::clear)
        if (before == null) return
        (before - now).forEach { tell(it, false) }
        (now - before).forEach { tell(it, true) }
    }

    @Synchronized
    fun publish(key: TileKey, content: TileContent): TileResult {
        if (key.tile != null && key !in offered.value && key !in contents.value) return TileResult.Refused
        if (!isSeen(key)) return TileResult.Unseen
        if (key in waiting) {
            waiting[key] = content
            return TileResult.Delayed
        }
        val delay = limit.take(key.packageName)
        if (delay == 0L) {
            show(key, content)
            return TileResult.Shown
        }
        // Only the newest content waits.
        waiting[key] = content
        later(delay) { showWaiting(key) }
        return TileResult.Delayed
    }

    @Synchronized
    private fun showWaiting(key: TileKey) {
        show(key, waiting.remove(key) ?: return)
    }

    private fun show(key: TileKey, content: TileContent) {
        contents.update { it + (key to content) }
        writer.execute { save(key, content) }
    }

    @Synchronized
    fun clear(key: TileKey) {
        waiting -= key
        contents.update { it - key }
        writer.execute { fileOf(key).delete() }
    }

    @Synchronized
    fun offer(offer: Offer) {
        val mine = offered.value.values.count { it.key.packageName == offer.key.packageName }
        if (offer.key !in offered.value && mine >= MOST_OFFERS) return
        offered.update { it + (offer.key to offer) }
        saveOffers()
    }

    /** An app was removed from the phone. */
    @Synchronized
    fun forget(packageName: String) {
        if (offered.value.keys.any { it.packageName == packageName }) {
            offered.update { all -> all.filterKeys { it.packageName != packageName } }
            saveOffers()
        }
        (contents.value.keys + waiting.keys).filter { it.packageName == packageName }.forEach(::clear)
    }

    // ---- on disk: one file per Tile, in the form the content travels in

    private fun fileOf(key: TileKey): File {
        val name = MessageDigest.getInstance("SHA-256").digest("${key.packageName}\n${key.tile.orEmpty()}".toByteArray())
        return File(folder, name.joinToString("") { "%02x".format(it) } + ".tile")
    }

    // An offer is kept too: a pinned Secondary Tile has to open after a restart, before its app has run.
    private val offersFile get() = File(folder, "offers.json")

    private fun saveOffers() {
        val all = offered.value.values.toList()
        writer.execute {
            val saved = JSONArray(all.map { offer ->
                JSONObject().put("package", offer.key.packageName).put("tile", offer.key.tile).put("name", offer.name).put("open", offer.open.toUri(Intent.URI_INTENT_SCHEME))
            })
            folder.mkdirs()
            val file = AtomicFile(offersFile)
            try {
                val out = file.startWrite()
                out.write(saved.toString().toByteArray())
                file.finishWrite(out)
            } catch (error: IOException) {
                Log.w(TAG, "cannot keep the offers", error)
            }
        }
    }

    private fun loadOffers(): Map<TileKey, Offer> = try {
        val saved = JSONArray(String(AtomicFile(offersFile).readFully()))
        (0 until saved.length()).map { saved.getJSONObject(it) }.associate {
            val key = TileKey(it.getString("package"), it.getString("tile"))
            key to Offer(key, it.getString("name"), Intent.parseUri(it.getString("open"), Intent.URI_INTENT_SCHEME))
        }
    } catch (_: IOException) {
        emptyMap()
    } catch (_: JSONException) {
        emptyMap()
    } catch (_: URISyntaxException) {
        emptyMap()
    }

    /** Waits until everything so far is on disk. */
    internal fun flush() = writer.submit {}.get()

    private fun save(key: TileKey, content: TileContent) {
        val file = AtomicFile(fileOf(key))
        // An image is not kept, and what is not kept must not leave older content behind.
        if (content is TileContent.Media || content is TileContent.Image) return file.delete()
        val saved = JSONObject().put("package", key.packageName).putOpt("tile", key.tile).put("content", jsonOf(content.toBundle()))
        folder.mkdirs()
        try {
            val out = file.startWrite()
            out.write(saved.toString().toByteArray())
            file.finishWrite(out)
        } catch (error: IOException) {
            Log.w(TAG, "cannot keep a tile", error)
        }
    }

    private fun load(): Map<TileKey, TileContent> = folder.listFiles().orEmpty().filter { it.extension == "tile" }.mapNotNull { file ->
        try {
            val saved = JSONObject(String(AtomicFile(file).readFully()))
            val key = TileKey(saved.getString("package"), saved.optString("tile").ifEmpty { null })
            tileContentFrom(bundleOf(saved.getJSONObject("content")))?.let { key to it }
        } catch (_: IOException) {
            null
        } catch (_: JSONException) {
            file.delete()
            null
        }
    }.toMap()

    private companion object {
        const val TAG = "TileStore"

        /** An app cannot fill the memory with Tiles nobody pinned. */
        const val MOST_OFFERS = 50
    }
}

/** The plain values of a bundle, each with its type. Whatever else is in it, as an action, is left out. */
@Suppress("DEPRECATION") // Only a reader that asks for no type can find out which one there is.
private fun jsonOf(bundle: Bundle): JSONObject = JSONObject().apply {
    for (key in bundle.keySet()) when (val value = bundle.get(key)) {
        is String -> put(key, JSONArray().put("text").put(value))
        is Int -> put(key, JSONArray().put("int").put(value))
        is Long -> put(key, JSONArray().put("long").put(value))
        is Float -> put(key, JSONArray().put("float").put(value.toDouble()))
        is Array<*> -> if (value.isArrayOf<String>()) put(key, JSONArray().put("texts").put(JSONArray(value.toList())))
    }
}

private fun bundleOf(json: JSONObject) = Bundle().apply {
    for (key in json.keys()) {
        val value = json.getJSONArray(key)
        when (value.getString(0)) {
            "text" -> putString(key, value.getString(1))
            "int" -> putInt(key, value.getInt(1))
            "long" -> putLong(key, value.getLong(1))
            "float" -> putFloat(key, value.getDouble(1).toFloat())
            "texts" -> value.getJSONArray(1).let { all -> putStringArray(key, Array(all.length(), all::getString)) }
        }
    }
}
