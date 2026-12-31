package org.cobogos.home.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import kotlin.math.max
import kotlin.math.min

/** The side a symbol is drawn at before it is trimmed. Trimmed, it is still larger than any place it is shown in. */
internal const val SYMBOL_PIXELS = 216

/** What is fainter than this is the edge of a shadow, not part of the symbol. */
private const val VISIBLE_ALPHA = 24

/**
 * Cuts away the empty margin around a symbol and centers it in a square. Android asks apps to leave a
 * margin around it, and each leaves a different one, so without this the symbols come out small and uneven.
 */
internal fun trimmed(symbol: Bitmap): Bitmap {
    val pixels = IntArray(symbol.width * symbol.height)
    symbol.getPixels(pixels, 0, symbol.width, 0, 0, symbol.width, symbol.height)
    var left = symbol.width
    var right = -1
    var top = symbol.height
    var bottom = -1
    for (y in 0 until symbol.height) for (x in 0 until symbol.width) {
        if (pixels[y * symbol.width + x] ushr 24 < VISIBLE_ALPHA) continue
        left = min(left, x)
        right = max(right, x)
        top = min(top, y)
        bottom = y
    }
    if (right < 0) return symbol
    val width = right - left + 1
    val height = bottom - top + 1
    val side = max(width, height)
    return Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).also {
        Canvas(it).drawBitmap(symbol, ((side - width) / 2 - left).toFloat(), ((side - height) / 2 - top).toFloat(), null)
    }
}
