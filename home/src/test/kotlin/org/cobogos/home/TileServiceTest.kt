package org.cobogos.home

import android.content.Intent
import java.io.File
import org.cobogos.home.tiles.MediaFacts
import org.cobogos.home.tiles.NotificationFacts
import org.cobogos.home.tiles.Offer
import org.cobogos.home.tiles.PublishLimit
import org.cobogos.home.tiles.TileKey
import org.cobogos.home.tiles.TileStore
import org.cobogos.home.tiles.derive
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileContract
import org.cobogos.tiles.TileResult
import org.cobogos.tiles.Tiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

class DerivationTest {
    private fun note(title: String, at: Long = 0, text: String = "", number: Int = 0, progress: Float? = null, ongoing: Boolean = false, sensitive: Boolean = false, summary: Boolean = false) =
        NotificationFacts("$title$at", title, text, at, number, progress, ongoing, sensitive, summary)

    @Test
    fun `nothing to say is the icon`() {
        assertEquals(TileContent.Icon, derive(emptyList(), null))
        assertEquals(TileContent.Icon, derive(listOf(note("Running", ongoing = true)), null))
        assertEquals(TileContent.Icon, derive(emptyList(), MediaFacts("", "")))
    }

    @Test
    fun `media comes before progress, and progress before what is waiting`() {
        val waiting = note("Ana", 3, "Hi")
        val download = note("Update", 1, "2 of 4 MB", progress = 0.5f, ongoing = true)
        assertTrue(derive(listOf(waiting, download), MediaFacts("Song", "Band")) is TileContent.Media)
        assertEquals(TileContent.Progress("Update", "2 of 4 MB", 0.5f), derive(listOf(waiting, download), null))
    }

    @Test
    fun `the newest is first, and a summary is not counted beside its children`() {
        val all = listOf(note("Ana", 1, "Hi"), note("Bruno", 2, "Yo", number = 2), note("3 messages", 3, summary = true))
        assertEquals(TileContent.Text(listOf("Bruno: Yo", "Ana: Hi"), 3), derive(all, null))
        assertEquals(TileContent.Text(listOf("3 messages"), 1), derive(all.takeLast(1), null))
    }

    @Test
    fun `sensitive words are never shown, only counted`() {
        assertEquals(TileContent.Count(1), derive(listOf(note("Bank", text = "Your code", sensitive = true)), null))
        assertEquals(TileContent.Text(listOf("Ana"), 2), derive(listOf(note("Bank", text = "Your code", sensitive = true), note("Ana")), null))
        assertEquals(TileContent.Icon, derive(listOf(note("Secret", progress = 0.5f, sensitive = true)), null))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TileServiceTest {
    @get:Rule val folder = TemporaryFolder()
    private var time = 0L
    private val waiting = mutableListOf<() -> Unit>()
    private lateinit var store: TileStore

    private fun open() = TileStore(folder.root, PublishLimit(burst = 2, regain = 1_000) { time }) { _, action -> waiting += action }

    @Before fun setUp() { store = open() }

    private val key = TileKey("org.sample")

    @Test
    fun `a burst passes, a loop waits, and only the newest content is shown after the wait`() {
        assertEquals(TileResult.Shown, store.publish(key, TileContent.Count(1)))
        assertEquals(TileResult.Shown, store.publish(key, TileContent.Count(2)))
        assertEquals(TileResult.Delayed, store.publish(key, TileContent.Count(3)))
        assertEquals(TileResult.Delayed, store.publish(key, TileContent.Count(4)))
        assertEquals(TileContent.Count(2), store.published.value[key])
        assertEquals(TileResult.Shown, store.publish(TileKey("org.other"), TileContent.Count(9)))
        waiting.single()()
        assertEquals(TileContent.Count(4), store.published.value[key])
    }

    @Test
    fun `what nobody sees is neither kept nor written, and its app is told`() {
        val told = mutableListOf<Pair<TileKey, Boolean>>()
        store = TileStore(folder.root, PublishLimit { 0 }, { key, seen -> told += key to seen }) { _, _ -> }
        store.watch(setOf(key))
        store.publish(key, TileContent.Count(1))
        store.watch(emptySet())
        assertEquals(TileResult.Unseen, store.publish(key, TileContent.Count(2)))
        store.flush()
        assertEquals(emptyMap<TileKey, TileContent>(), store.published.value)
        assertEquals(0, folder.root.listFiles().orEmpty().count { it.extension == "tile" })
        store.watch(setOf(key))
        assertNull("nothing old comes back", store.published.value[key])
        assertEquals(listOf(key to false, key to true), told)
    }

    @Test
    fun `clearing drops what was waiting too`() {
        repeat(3) { store.publish(key, TileContent.Count(it)) }
        store.clear(key)
        waiting.single()()
        assertNull(store.published.value[key])
    }

    @Test
    fun `content and offers survive a restart, and a removed app leaves nothing`() {
        val secondary = TileKey("org.sample", "chat")
        assertEquals(TileResult.Refused, store.publish(secondary, TileContent.Count(1)))
        store.offer(Offer(secondary, "Chat", Intent("open").setPackage("org.sample").putExtra("id", 7)))
        store.publish(key, TileContent.Text(listOf("Hello"), 1))
        store.publish(secondary, TileContent.Count(5))
        store.flush()
        store = open()
        assertEquals(TileContent.Text(listOf("Hello"), 1), store.published.value[key])
        assertEquals(TileContent.Count(5), store.published.value[secondary])
        val offer = store.offers.value.getValue(secondary)
        assertEquals("Chat", offer.name)
        assertEquals("org.sample", offer.open.`package`)
        assertEquals(7, offer.open.getIntExtra("id", 0))
        store.forget("org.sample")
        store.flush()
        assertEquals(emptyMap<TileKey, Any>(), open().published.value + open().offers.value)
    }

    @Test
    fun `what cannot be kept does not leave older content behind`() {
        store.publish(key, TileContent.Count(1))
        store.publish(key, TileContent.Media("Song", "Band"))
        store.flush()
        assertNull(open().published.value[key])
    }

    @Test
    fun `a broken file is dropped`() {
        File(folder.root, "broken.tile").writeBytes(byteArrayOf(1, 2, 3))
        File(folder.root, "offers.json").writeText("{")
        assertEquals(0, open().published.value.size)
    }

    @Test
    fun `an app reaches the service through the tile API, and changes only its own tiles`() {
        val context = RuntimeEnvironment.getApplication()
        shadowOf(ShadowContentResolver.getProvider(TileContract.uri)).setCallingPackage(context.packageName)
        val tiles = Tiles(context)
        assertEquals(TileContract.VERSION, tiles.version)
        assertEquals(TileResult.Shown, tiles.publish(TileContent.Count(3)))
        val service = (context as HomeApplication).tiles
        assertEquals(mapOf(TileKey(context.packageName) to TileContent.Count(3)), service.published.value)
        assertEquals("an offer leads only into the app itself", TileResult.Refused, tiles.offer("x", "X", Intent().setClassName("org.other", "Main")))
        assertEquals(TileResult.Shown, tiles.offer("x", "X", Intent("open").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)))
        assertEquals("nothing is lent", 0, service.offers.value.values.single().open.flags)
        assertEquals(context.packageName, service.offers.value.values.single().open.`package`)
    }
}
