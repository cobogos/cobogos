package org.cobogos.home

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.cobogos.home.apps.PlatformApps
import org.cobogos.home.apps.PlatformDirectory
import org.cobogos.home.recents.OpenedTasks
import org.cobogos.home.recents.PlatformTasks
import org.cobogos.home.recents.RecentTasks
import org.cobogos.home.system.AndroidPlatform
import org.cobogos.home.system.follow
import org.cobogos.home.system.followOpacity
import org.cobogos.home.system.followTheme
import org.cobogos.home.system.isDark
import org.cobogos.home.system.takeTheme
import org.cobogos.home.system.whenUnlocked
import org.cobogos.home.tiles.ListenerSources
import org.cobogos.home.tiles.PublishLimit
import org.cobogos.home.tiles.TileKey
import org.cobogos.home.tiles.TileStore
import org.cobogos.tiles.TileContract

/** Holds what outlives the screen: Home and the tile service are one process. */
class HomeApplication : Application() {
    // The tile service may be called before onCreate, so everything is made when it is first needed.
    val tiles by lazy {
        val handler = Handler(Looper.getMainLooper())
        TileStore(File(filesDir, "tiles"), PublishLimit(now = SystemClock::elapsedRealtime), ::tellSeen) { delay, action -> handler.postDelayed(action, delay) }
    }
    private fun tellSeen(key: TileKey, seen: Boolean) =
        sendBroadcast(Intent(TileContract.ACTION_SEEN).setPackage(key.packageName).putExtra(TileContract.KEY_TILE, key.tile).putExtra(TileContract.KEY_SEEN, seen))

    private val saved by lazy { getSharedPreferences("home", Context.MODE_PRIVATE) }
    private val scope = MainScope()
    val preferences: PreferenceStore by lazy { LocalPreferences(saved) }
    val apps by lazy { PlatformApps(this) }
    val recents: RecentTasks by lazy {
        // Only the system image gives this one.
        if (checkSelfPermission("android.permission.REMOVE_TASKS") == PackageManager.PERMISSION_GRANTED) PlatformTasks(this, model, scope, Dispatchers.IO)
        else OpenedTasks(model, apps)
    }

    /** Whether Home came with the system, and so may change the look of the whole phone. */
    val inImage by lazy { checkSelfPermission("android.permission.CHANGE_OVERLAY_PACKAGES") == PackageManager.PERMISSION_GRANTED }

    private val phoneIsDark by lazy { MutableStateFlow(isDark()) }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        phoneIsDark.value = isDark()
    }

    override fun onCreate() {
        super.onCreate()
        if (inImage) {
            val platform = AndroidPlatform(this)
            // SystemUI connects to Home before the first unlock, when the preferences cannot be read yet.
            whenUnlocked {
                scope.launch(Dispatchers.IO) {
                    // The theme of the phone is taken before Home sets any, or the choice made in the setup wizard would be lost.
                    preferences.takeTheme(phoneIsDark.value)
                    launch { preferences.followTheme(phoneIsDark) }
                    platform.follow(preferences.preferences)
                }
                scope.launch(Dispatchers.IO) { platform.followOpacity(preferences.preferences) }
            }
        }
    }

    val model by lazy { HomeModel(scope, Dispatchers.IO, apps, PlatformDirectory(this), ListenerSources, tiles, GridStore(saved), preferences) }
}
