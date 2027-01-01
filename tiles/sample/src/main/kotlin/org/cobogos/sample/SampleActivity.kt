package org.cobogos.sample

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import org.cobogos.brise.Brise
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.Button
import org.cobogos.brise.ListItem
import org.cobogos.brise.Text
import org.cobogos.brise.resolve
import org.cobogos.tiles.TileAction
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileResult
import org.cobogos.tiles.TileRow
import org.cobogos.tiles.TileTemplate
import org.cobogos.tiles.Tiles

/** Publishes each Tile Template through the public tile API, as any app would. */
class SampleActivity : ComponentActivity() {
    private val tiles by lazy { Tiles(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BriseTheme {
                val tokens = Brise.tokens
                var last by remember { mutableStateOf(if (tiles.version == 0) "This system has no Tiles." else "Tile API version ${tiles.version}.") }
                fun said(what: String, result: TileResult) { last = "$what: $result" }
                Column(
                    Modifier.fillMaxSize().background(tokens.colorBackground).verticalScroll(rememberScrollState()).safeDrawingPadding().padding(tokens.space5),
                    Arrangement.spacedBy(tokens.space3),
                ) {
                    Text("tiles", style = tokens.typeDisplay)
                    Text(last, color = tokens.colorTextSecondary)
                    TileTemplate.entries.forEach { template ->
                        ListItem(template.name, detail = "Publish") { said(template.name, tiles.publish(example(template))) }
                    }
                    Button("Offer a Secondary Tile", {
                        said("Offer", tiles.offer("section", "Sample section", Intent(this@SampleActivity, SampleActivity::class.java)))
                    }, outlined = true)
                    Button("Clear", { said("Clear", tiles.clear()) }, outlined = true)
                }
            }
        }
    }

    private fun example(template: TileTemplate): TileContent = when (template) {
        TileTemplate.Icon -> TileContent.Icon
        TileTemplate.Count -> TileContent.Count(7)
        TileTemplate.Text -> TileContent.Text(listOf("First", "Second", "Third", "Fourth", "Fifth").map { "$it line of the sample" }, 5) // More than fit, so the Tile turns over.
        TileTemplate.Value -> TileContent.Value("", "Tea", System.currentTimeMillis() + FIVE_MINUTES)
        TileTemplate.Image -> TileContent.Image(picture(), "A picture")
        TileTemplate.Media -> TileContent.Media("Sample song", "Sample artist", picture(), false)
        TileTemplate.Progress -> step(this, 1)
        TileTemplate.List -> TileContent.Rows(listOf(TileRow("First", "9 am"), TileRow("Second", "11 am"), TileRow("Third", "3 pm")))
    }

    private fun picture(): Bitmap {
        val tokens = BrisePreferences().resolve()
        return Bitmap.createBitmap(PICTURE, PICTURE, Bitmap.Config.ARGB_8888).also {
            val canvas = Canvas(it)
            canvas.drawColor(tokens.colorPaletteMareFill.toArgb())
            canvas.drawCircle(PICTURE / 2f, PICTURE / 2f, PICTURE / 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.colorPaletteIpeFill.toArgb() })
        }
    }

    private companion object {
        const val FIVE_MINUTES = 5 * 60_000L
        const val PICTURE = 400
    }
}

private const val STEPS = 4
private const val STEP = "step"

private fun step(context: Context, step: Int): TileContent {
    val next = PendingIntent.getBroadcast(context, 0, Intent(context, ActionReceiver::class.java).putExtra(STEP, step % STEPS + 1), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    return TileContent.Progress("Sample", "Step $step of $STEPS", step.toFloat() / STEPS, listOf(TileAction("Next", next)))
}

/** A Tile Action reaches the app without opening it. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Tiles(context).publish(step(context, intent.getIntExtra(STEP, 1)))
    }
}
