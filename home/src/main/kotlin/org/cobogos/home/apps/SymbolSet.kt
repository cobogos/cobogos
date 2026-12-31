package org.cobogos.home.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.Log
import androidx.core.graphics.PathParser
import java.io.IOException
import java.io.InputStream
import java.util.zip.InflaterInputStream

/**
 * The community set of app symbols, Lawnicons, for apps that bring no symbol of their own. The file is
 * made by tools/icons/lawnicons.py, which also says how it is written.
 */
class SymbolSet(open: () -> InputStream) {
    private class Contents(val symbols: Map<String, String>, val apps: Map<String, String>)

    private val contents by lazy {
        val symbols = HashMap<String, String>()
        val apps = HashMap<String, String>()
        try {
            InflaterInputStream(open()).bufferedReader().useLines { lines ->
                for (line in lines) {
                    val (kind, key, value) = line.split('\t')
                    if (kind == "I") symbols[key] = value else apps[key] = value
                }
            }
        } catch (error: IOException) {
            Log.w("SymbolSet", "cannot read the symbols", error)
        }
        // An app that renamed its first screen is still the same app, so its package alone finds it too.
        Contents(symbols, apps + apps.entries.groupBy({ it.key.substringBefore('/') }, { it.value }).filterValues { it.distinct().size == 1 }.mapValues { it.value.first() })
    }

    /** The symbol of an app, white on nothing, or null when the set has none. */
    fun symbolOf(packageName: String, activity: String): Bitmap? {
        val name = contents.apps["$packageName/$activity"] ?: contents.apps[packageName] ?: return null
        return contents.symbols[name]?.let(::draw)
    }

    private fun draw(shapes: String): Bitmap {
        val bitmap = Bitmap.createBitmap(SYMBOL_PIXELS, SYMBOL_PIXELS, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(SYMBOL_PIXELS / SIDE, SYMBOL_PIXELS / SIDE)
        for (shape in shapes.split('|')) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE } // rule: a mask, which takes its color where it is shown
            var data = shape.drop(1)
            if (shape[0] == 'S') {
                val (width, cap, join, path) = data.split(',', limit = 4)
                data = path
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = width.toFloat()
                paint.strokeCap = when (cap) { "r" -> Paint.Cap.ROUND; "s" -> Paint.Cap.SQUARE; else -> Paint.Cap.BUTT }
                paint.strokeJoin = when (join) { "r" -> Paint.Join.ROUND; "b" -> Paint.Join.BEVEL; else -> Paint.Join.MITER }
            }
            val path = PathParser.createPathFromPathData(data)
            if (shape[0] == 'E') path.fillType = Path.FillType.EVEN_ODD
            canvas.drawPath(path, paint)
        }
        return bitmap
    }

    private companion object {
        /** The square Lawnicons are drawn on. */
        const val SIDE = 192f
    }
}
