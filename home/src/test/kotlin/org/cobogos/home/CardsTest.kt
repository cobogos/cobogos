package org.cobogos.home

import android.graphics.Bitmap
import org.cobogos.home.recents.Cards
import org.cobogos.home.recents.RecentTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CardsTest {
    private val cards = Cards()
    private val notes = RecentTask(1, Samples.app("Notes"))
    private val maps = RecentTask(2, Samples.app("Maps"))

    private fun picture() = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    private fun pictureOf(task: RecentTask) = cards.tasks.value.single { it.id == task.id }.snapshot

    @Test
    fun `the picture android takes when the app is left replaces the one from before`() {
        val before = picture()
        val now = picture()
        cards.show(listOf(maps, notes))
        cards.found(notes.id, before)
        cards.taken(notes.id, now)
        assertSame(now, pictureOf(notes))
        assertEquals(null, pictureOf(maps))
    }

    @Test
    fun `a picture asked for earlier does not cover the new one`() {
        val now = picture()
        cards.show(listOf(notes))
        cards.taken(notes.id, now)
        cards.found(notes.id, picture())
        assertSame(now, pictureOf(notes))
    }

    @Test
    fun `opened again, a card starts with its last picture and takes the next`() {
        val last = picture()
        val next = picture()
        cards.show(listOf(notes))
        cards.taken(notes.id, last)
        cards.show(listOf(maps, notes))
        assertSame(last, pictureOf(notes))
        cards.found(notes.id, next)
        assertSame(next, pictureOf(notes))
    }

    @Test
    fun `a closed app takes its card, and its picture brings nothing back`() {
        cards.show(listOf(maps, notes))
        cards.remove(notes.id)
        cards.taken(notes.id, picture())
        assertEquals(listOf(maps), cards.tasks.value)
    }
}
