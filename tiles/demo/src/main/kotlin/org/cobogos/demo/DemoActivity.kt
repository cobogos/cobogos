package org.cobogos.demo

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Log
import org.cobogos.tiles.TileAction
import org.cobogos.tiles.TileActionIcon
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileRow
import org.cobogos.tiles.Tiles

/** Publishes what its Tile shows, which is all made up, and closes. */
class DemoActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
        val template = app.metaData.getString("template").orEmpty()
        Log.i("CobogosDemo", "$template: ${Tiles(this).publish(example(template))}")
        finish()
    }

    private fun example(template: String): TileContent = when (template) {
        "count" -> TileContent.Count(3)
        "text" -> TileContent.Text(listOf("Lia: I'm at the door", "Lia: did you bring the bread?", "Davi: see you at eight"), 3)
        "value" -> TileContent.Value("", "Tea", System.currentTimeMillis() + TEA, action("Pause", TileActionIcon.Pause))
        "image" -> TileContent.Image(picture(R.drawable.photo), "Two years ago")
        "media" -> TileContent.Media(
            "Maré alta", "Os Cobogós", picture(R.drawable.cover), true,
            listOf(action("Previous", TileActionIcon.Previous), action("Pause", TileActionIcon.Pause), action("Next", TileActionIcon.Next)),
        )
        "progress" -> TileContent.Progress("7:40 PM", "On the way", 0.6f)
        "list" -> TileContent.Rows(listOf(TileRow("Dentist", "9:00 AM"), TileRow("Lunch with Ana", "12:30 PM"), TileRow("Football", "7:00 PM")))
        else -> TileContent.Icon
    }

    private fun action(name: String, icon: TileActionIcon) =
        TileAction(name, PendingIntent.getActivity(this, icon.ordinal, Intent(this, DemoActivity::class.java), PendingIntent.FLAG_IMMUTABLE), icon)

    private fun picture(id: Int) = BitmapFactory.decodeResource(resources, id)

    private companion object {
        const val TEA = 4 * 60_000L + 30_000
    }
}
