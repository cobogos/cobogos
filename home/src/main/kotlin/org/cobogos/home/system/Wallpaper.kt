package org.cobogos.home.system

import android.annotation.SuppressLint
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Handler
import android.os.Looper
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** Whether marks on the wallpaper have to be dark to be read: at its top, under the status bar, and at its bottom, under the buttons. */
data class DarkMarks(val top: Boolean, val bottom: Boolean)

/** What the wallpaper asks for, and again each time it changes. Null when Android cannot tell. */
fun Context.darkMarksOnWallpaper(): Flow<DarkMarks?> = callbackFlow {
    val wallpaper = getSystemService(WallpaperManager::class.java)
    val listener = WallpaperManager.OnColorsChangedListener { colors, which -> if (which and WallpaperManager.FLAG_SYSTEM != 0) trySend(colors) }
    wallpaper.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
    trySend(wallpaper.getWallpaperColors(WallpaperManager.FLAG_SYSTEM))
    awaitClose { wallpaper.removeOnColorsChangedListener(listener) }
}.buffer(Channel.CONFLATED).map { colors -> marksOfPicture() ?: colors?.let { whole(it) } }.distinctUntilChanged().flowOn(Dispatchers.IO)

/** Without the picture, Android's own guess for the whole of it. */
private fun whole(colors: WallpaperColors): DarkMarks {
    val dark = colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0
    return DarkMarks(dark, dark)
}

/** Read from the picture itself, which only an app of the image may see. Null for the others, and for a live wallpaper. */
@SuppressLint("MissingPermission")
private fun Context.marksOfPicture(): DarkMarks? {
    val wallpaper = getSystemService(WallpaperManager::class.java)
    if (wallpaper.wallpaperInfo != null) return null
    return try {
        (wallpaper.drawable as? BitmapDrawable)?.bitmap?.let(::darkMarks)
    } catch (_: SecurityException) {
        null
    } finally {
        wallpaper.forgetLoadedWallpaper()
    }
}

internal fun darkMarks(picture: Bitmap): DarkMarks = DarkMarks(top = darkReads(picture.band(0f, STATUS_BAND)), bottom = darkReads(picture.band(1 - BUTTON_BAND, 1f)))

/** The colors of a band of the picture, as few as it takes to judge it. */
private fun Bitmap.band(from: Float, to: Float): IntArray {
    val top = (height * from).toInt().coerceIn(0, height - 1)
    val band = Bitmap.createBitmap(this, 0, top, width, ((height * to).toInt() - top).coerceIn(1, height - top))
    // The picture may be in the memory of the GPU, where its colors cannot be read.
    val small = band.copy(Bitmap.Config.ARGB_8888, false).scale(SAMPLES_ACROSS, SAMPLES_DOWN)
    return IntArray(SAMPLES_ACROSS * SAMPLES_DOWN).also { small.getPixels(it, 0, SAMPLES_ACROSS, 0, 0, SAMPLES_ACROSS, SAMPLES_DOWN) }
}

/** Whether dark marks are read over more of these colors than light ones. */
internal fun darkReads(colors: IntArray): Boolean {
    fun reads(mark: Double, color: Int): Boolean {
        val under = ColorUtils.calculateLuminance(color)
        return (maxOf(mark, under) + 0.05) / (minOf(mark, under) + 0.05) >= LEGIBLE
    }
    val dark = colors.count { reads(0.0, it) }
    val light = colors.count { reads(1.0, it) }
    return if (dark == light) colors.sumOf { ColorUtils.calculateLuminance(it) } / colors.size > MIDDLE else dark > light
}

/** The contrast an icon needs, from WCAG 2. */
private const val LEGIBLE = 3.0

/** The luminance at which black and white are read equally well. */
private const val MIDDLE = 0.179

// How much of the height of the screen the status bar, and the buttons after the last Tile, take.
private const val STATUS_BAND = 0.05f
private const val BUTTON_BAND = 0.12f
private const val SAMPLES_ACROSS = 48
private const val SAMPLES_DOWN = 8
