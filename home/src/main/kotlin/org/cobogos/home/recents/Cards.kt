package org.cobogos.home.recents

import android.graphics.Bitmap
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The cards of multitasking and their pictures. The picture of the app just left is taken while its
 * card is already on screen, so a picture may be asked for, and also arrive by itself.
 */
class Cards {
    private val current = MutableStateFlow(emptyList<RecentTask>())
    private val arrived: MutableSet<Int> = ConcurrentHashMap.newKeySet()
    val tasks = current.asStateFlow()

    /** The apps there are now. Each keeps its last picture until there is another. */
    fun show(tasks: List<RecentTask>) {
        arrived.clear()
        val old = current.value.associateBy { it.id }
        current.value = tasks.map { it.copy(snapshot = old[it.id]?.snapshot) }
    }

    /** A picture that was asked for. It is older than one that arrived in the meantime. */
    fun found(task: Int, snapshot: Bitmap) {
        if (task !in arrived) put(task, snapshot)
    }

    /** A picture that Android has just taken. */
    fun taken(task: Int, snapshot: Bitmap) {
        arrived += task
        put(task, snapshot)
    }

    fun remove(task: Int) = current.update { all -> all.filter { it.id != task } }

    private fun put(task: Int, snapshot: Bitmap) = current.update { all -> all.map { if (it.id == task) it.copy(snapshot = snapshot) else it } }
}
