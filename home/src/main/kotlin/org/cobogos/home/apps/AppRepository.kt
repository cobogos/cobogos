package org.cobogos.home.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.cobogos.home.grid.PinnedTile
import org.cobogos.home.grid.TileGridState
import org.cobogos.home.grid.TileId
import org.cobogos.tiles.TileContract
import org.cobogos.tiles.TileSize

/** The apps of the phone. In tests another implementation stands in. */
interface AppRepository {
    /** Emits when an app was added, changed, or removed. A removed app is named. */
    val changes: Flow<String?>

    fun load(): List<App>

    /** Whether the app is still on the phone, even if it cannot be opened now, as when its profile is paused. */
    fun isInstalled(id: TileId): Boolean
    fun open(id: TileId, options: Bundle?): Boolean

    /** Opens the page Android has about the app. */
    fun showInfo(id: TileId): Boolean

    /** What asks Android to remove the app: it confirms with the user, and does it. */
    fun removal(id: TileId): Intent?

    /** Apps that asked for no Tile content to be derived from them. */
    fun refusesDerived(packageName: String): Boolean
    fun factoryGrid(): TileGridState
}

class PlatformApps(private val context: Context) : AppRepository {
    private val launcher = context.getSystemService(LauncherApps::class.java)
    private val symbols = SymbolSet { context.assets.open("lawnicons.pack") }
    private val users = context.getSystemService(UserManager::class.java)

    override val changes: Flow<String?> = callbackFlow {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) { trySend(packageName) }
            override fun onPackageAdded(packageName: String, user: UserHandle) { trySend(null) }
            override fun onPackageChanged(packageName: String, user: UserHandle) { trySend(null) }
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) { trySend(null) }
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) { trySend(null) }
        }
        launcher.registerCallback(callback, Handler(Looper.getMainLooper()))
        awaitClose { launcher.unregisterCallback(callback) }
    }

    private fun idOf(info: LauncherActivityInfo) = TileId(info.componentName.packageName, info.componentName.className, users.getSerialNumberForUser(info.user))

    override fun load(): List<App> = launcher.profiles.flatMap { user ->
        launcher.getActivityList(null, user).map { info -> App(idOf(info), info.label.toString().trim().ifEmpty { info.componentName.packageName }, symbolOf(info), info.applicationInfo.isRemovable) }
    }

    /** The order of docs/brise/icons.md: the symbol of the app, that of the community set, and only then the icon in its colors. */
    private fun symbolOf(info: LauncherActivityInfo): AppSymbol? {
        val icon = info.getIcon(0) ?: return null
        val monochrome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) (icon as? AdaptiveIconDrawable)?.monochrome else null
        val symbol = monochrome?.toBitmap(SYMBOL_PIXELS, SYMBOL_PIXELS) ?: symbols.symbolOf(info.componentName.packageName, info.componentName.className) ?: return AppSymbol.Color(icon)
        return AppSymbol.Monochrome(BitmapDrawable(context.resources, trimmed(symbol)))
    }

    override fun isInstalled(id: TileId): Boolean {
        val user = users.getUserForSerialNumber(id.user) ?: return false
        return try {
            launcher.getApplicationInfo(id.packageName, PackageManager.MATCH_UNINSTALLED_PACKAGES, user)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    override fun open(id: TileId, options: Bundle?) = attempt(id) { app, user -> launcher.startMainActivity(app, user, null, options) }

    override fun showInfo(id: TileId) = attempt(id) { app, user -> launcher.startAppDetailsActivity(app, user, null, null) }

    private fun attempt(id: TileId, start: (ComponentName, UserHandle) -> Unit): Boolean {
        val user = users.getUserForSerialNumber(id.user) ?: return false
        return try {
            start(ComponentName(id.packageName, id.activity), user)
            true
        } catch (error: RuntimeException) {
            Log.w("PlatformApps", "cannot open ${id.packageName}", error)
            false
        }
    }

    override fun removal(id: TileId): Intent? {
        val user = users.getUserForSerialNumber(id.user) ?: return null
        return Intent(Intent.ACTION_DELETE, Uri.fromParts("package", id.packageName, null)).putExtra(Intent.EXTRA_USER, user)
    }

    override fun refusesDerived(packageName: String): Boolean = try {
        context.packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA).metaData?.getBoolean(TileContract.META_NO_DERIVED) == true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    /** The grid of a new phone: whichever apps answer for these tasks, in the arrangement of the design. */
    override fun factoryGrid(): TileGridState {
        fun category(name: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, name)
        val wanted = listOf(
            category(Intent.CATEGORY_APP_MUSIC) to TileSize.Wide,
            category(Intent.CATEGORY_APP_MESSAGING) to TileSize.Medium,
            category(Intent.CATEGORY_APP_GALLERY) to TileSize.Medium,
            Intent(Intent.ACTION_DIAL) to TileSize.Small,
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA) to TileSize.Small,
            Intent(Intent.ACTION_VIEW, Uri.parse("https://cobogos.org")).addCategory(Intent.CATEGORY_BROWSABLE) to TileSize.Small,
            Intent(Settings.ACTION_SETTINGS) to TileSize.Small,
            Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()) to TileSize.Medium,
            category(Intent.CATEGORY_APP_CONTACTS) to TileSize.Medium,
        )
        val me = android.os.Process.myUserHandle()
        val tiles = wanted.mapNotNull { (intent, size) ->
            val found = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName ?: return@mapNotNull null
            // When several apps answer, Android names its own chooser, which has no entry in the list of apps.
            launcher.getActivityList(found, me).firstOrNull()?.let { PinnedTile(idOf(it), size) }
        }
        return TileGridState(tiles.distinctBy { it.id })
    }
}
