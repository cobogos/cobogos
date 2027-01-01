package org.cobogos.home.recents

import android.graphics.Bitmap
import android.graphics.Rect
import kotlinx.coroutines.flow.Flow
import org.cobogos.home.apps.App

/** An app that was used, with the last thing it showed. */
data class RecentTask(val id: Int, val app: App, val snapshot: Bitmap? = null)

/**
 * The recent apps, oldest first. Only the system image gives them all, with their snapshots: as an
 * ordinary app, Home knows just what it opened itself.
 */
interface RecentTasks {
    val tasks: Flow<List<RecentTask>>
    val canSplit: Boolean

    /** Reads the tasks again. Multitasking asks for it each time it opens. */
    fun refresh() = Unit

    /** A card is on screen, or is about to be, and its picture is wanted. */
    fun want(task: Int) = Unit

    /** That card is no longer near the screen: its picture is let go. */
    fun letGo(task: Int) = Unit

    /** Multitasking is over. Nothing of it stays in memory. */
    fun end() = Unit
    fun open(task: RecentTask, from: Rect? = null)
    fun split(first: RecentTask, second: RecentTask)
    fun close(task: RecentTask)
    fun closeAll()
}
