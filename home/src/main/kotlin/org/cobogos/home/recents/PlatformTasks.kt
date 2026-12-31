package org.cobogos.home.recents

import android.app.ActivityManager
import android.app.ActivityManager.RecentTaskInfo
import android.app.ActivityOptions
import android.app.ActivityTaskManager
import android.app.IActivityTaskManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.RemoteException
import android.util.Log
import com.android.wm.shell.splitscreen.ISplitScreen
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.cobogos.home.HomeModel
import org.cobogos.home.apps.App
import org.cobogos.home.grid.TileId

/**
 * Every recent app of the phone, with its picture. It needs the permissions listed in
 * home/permissions.json, which only the system image can give.
 */
class PlatformTasks(private val context: Context, private val model: HomeModel, private val scope: CoroutineScope, private val io: CoroutineDispatcher) : RecentTasks {
    private val current = MutableStateFlow(emptyList<RecentTask>())
    override val tasks = current.asStateFlow()

    /** The door to split screen. SystemUI hands it over when it connects. */
    @Volatile
    var splitter: ISplitScreen? = null
    override val canSplit get() = splitter != null

    override fun refresh() {
        scope.launch(io) {
            val apps = model.state.value.letters.flatMap { it.apps }.groupBy { it.id.packageName }
            @Suppress("DEPRECATION") // It gives an ordinary app only its own tasks, and the launcher all of them.
            val found = context.getSystemService(ActivityManager::class.java).getRecentTasks(MOST_TASKS, ActivityManager.RECENT_IGNORE_UNAVAILABLE)
            // The cards come at once, and each picture as soon as it is read.
            val old = current.value.associateBy { it.id }
            current.value = found.asReversed().mapNotNull { info -> appOf(info, apps)?.let { RecentTask(info.taskId, it, old[info.taskId]?.snapshot) } }
            for (info in found) {
                val snapshot = snapshotOf(info.taskId) ?: continue
                current.update { all -> all.map { if (it.id == info.taskId) it.copy(snapshot = snapshot) else it } }
            }
        }
    }

    private fun appOf(info: RecentTaskInfo, apps: Map<String, List<App>>): App? {
        val component = info.baseIntent.component ?: info.topActivity ?: return null
        if (component.packageName == context.packageName) return null
        val known = apps[component.packageName] ?: return App(TileId(component.packageName, component.className), labelOf(component.packageName))
        return known.find { it.id.activity == component.className } ?: known.first()
    }

    private fun labelOf(packageName: String): String = try {
        context.packageManager.run { getApplicationLabel(getApplicationInfo(packageName, 0)).toString() }
    } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
        packageName
    }

    private fun snapshotOf(task: Int): Bitmap? = ask { it.taskSnapshotManager.getTaskSnapshot(task, NEVER, RESOLUTION_ANY)?.wrapToBitmap() }

    /** The system may refuse, and a task may be gone by the time it is asked for. Neither brings Home down. */
    private fun <T> ask(question: (IActivityTaskManager) -> T): T? = try {
        question(ActivityTaskManager.getService())
    } catch (error: RemoteException) {
        Log.w(TAG, "the system did not answer", error)
        null
    } catch (error: RuntimeException) {
        Log.w(TAG, "the system refused", error)
        null
    }

    override fun open(task: RecentTask, from: Rect?) {
        ask { it.startActivityFromRecents(task.id, ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()) }
        model.opened(task.app.id)
    }

    override fun split(first: RecentTask, second: RecentTask) {
        try {
            splitter?.startTasks(first.id, null, second.id, null, TOP_OR_LEFT, IN_HALVES, null, null)
        } catch (error: RemoteException) {
            Log.w(TAG, "cannot split the screen", error)
        }
    }

    override fun close(task: RecentTask) {
        current.update { all -> all.filter { it.id != task.id } }
        scope.launch(io) { ask { it.removeTask(task.id) } }
    }

    override fun closeAll() {
        current.value = emptyList()
        scope.launch(io) { ask { it.removeAllVisibleRecentTasks() } }
    }

    private companion object {
        const val TAG = "PlatformTasks"
        const val MOST_TASKS = 30

        // Values of the platform, from TaskSnapshotManager and SplitScreenConstants.
        const val NEVER = -1L
        const val RESOLUTION_ANY = 3
        const val TOP_OR_LEFT = 0
        const val IN_HALVES = 1
    }
}
