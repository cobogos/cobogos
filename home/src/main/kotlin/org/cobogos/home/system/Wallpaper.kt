package org.cobogos.home.system

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn

/** Whether dark marks are legible on the wallpaper, and again each time it changes. Null when Android cannot tell. */
fun Context.darkMarksOnWallpaper(): Flow<Boolean?> = callbackFlow {
    val wallpaper = getSystemService(WallpaperManager::class.java)
    val listener = WallpaperManager.OnColorsChangedListener { colors, which -> if (which and WallpaperManager.FLAG_SYSTEM != 0) trySend(colors.takeDark()) }
    wallpaper.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
    trySend(wallpaper.getWallpaperColors(WallpaperManager.FLAG_SYSTEM).takeDark())
    awaitClose { wallpaper.removeOnColorsChangedListener(listener) }
}.flowOn(Dispatchers.IO)

private fun WallpaperColors?.takeDark(): Boolean? = this?.let { it.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0 }
