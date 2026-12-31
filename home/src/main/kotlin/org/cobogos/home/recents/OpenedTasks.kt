package org.cobogos.home.recents

import android.graphics.Rect
import kotlinx.coroutines.flow.map
import org.cobogos.home.HomeModel
import org.cobogos.home.apps.AppRepository

/** The apps opened from Home. An ordinary app is told of no others, and can end none of them. */
class OpenedTasks(private val model: HomeModel, private val apps: AppRepository) : RecentTasks {
    override val tasks = model.state.map { state -> state.recent.reversed().map { RecentTask(it.id.hashCode(), it) } }
    override val canSplit = false

    override fun open(task: RecentTask, from: Rect?) {
        if (apps.open(task.app.id, null)) model.opened(task.app.id)
    }
    override fun split(first: RecentTask, second: RecentTask) = Unit
    override fun close(task: RecentTask) = model.forget(task.app.id)
    override fun closeAll() = model.forget(null)
}
