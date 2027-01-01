package org.cobogos.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toArgb
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.resolve
import org.cobogos.home.apps.App
import org.cobogos.home.apps.Person
import org.cobogos.home.apps.SettingEntry
import org.cobogos.home.apps.byLetter
import org.cobogos.home.grid.PinnedTile
import org.cobogos.home.grid.Spot
import org.cobogos.home.grid.TileId
import org.cobogos.home.ui.HomeActions
import org.cobogos.home.ui.HomeState
import org.cobogos.home.ui.TileModel
import org.cobogos.tiles.TileAction
import org.cobogos.tiles.TileActionIcon
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileRow
import org.cobogos.tiles.TileSize

/** The same Tiles the prototype shows, so that the two can be laid side by side. */
object Samples {
    fun id(name: String) = TileId("sample.${name.lowercase()}", "Main")
    fun app(name: String) = App(id(name), name, removable = name in setOf("Notes", "Maps"))

    val artwork: Bitmap by lazy {
        val tokens = BrisePreferences().resolve()
        Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = Canvas(bitmap)
            canvas.drawColor(tokens.colorPaletteIpeFill.toArgb())
            canvas.drawCircle(100f, 100f, 64f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.colorPaletteUrucumFill.toArgb() })
        }
    }
    private val controls = listOf(TileActionIcon.Previous, TileActionIcon.Pause, TileActionIcon.Next).map { TileAction(it.name, null, it) }

    private fun tile(name: String, icon: String, size: TileSize, content: TileContent = TileContent.Icon) =
        TileModel(PinnedTile(id(name), size, icon = icon), app(name), content)

    val tiles by lazy {
        listOf(
            tile("Music", "music", TileSize.Wide, TileContent.Media("Meant to Live", "Switchfoot", artwork, true, controls)),
            tile("Messages", "message", TileSize.Medium, TileContent.Text(listOf("Ana: be there in ten minutes", "Bruno: did you see the new build?", "Carla: 2 new messages"), 3)),
            tile("Workout", "workout", TileSize.Medium, TileContent.Progress("Bench press", "Set 3 of 4", 0.5f, listOf(TileAction("Done", null), TileAction("Skip", null)))),
            tile("Phone", "phone", TileSize.Small, TileContent.Count(2)),
            tile("Camera", "camera", TileSize.Small),
            tile("Timer", "timer", TileSize.Small, TileContent.Value("04:32", "Timer")),
            tile("Settings", "gear", TileSize.Small),
            tile("Calendar", "calendar", TileSize.Large, TileContent.Rows(listOf(TileRow("Design review", "2 to 3 pm"), TileRow("Lunch with Ana", "12:30"), TileRow("Gym", "6 pm"), TileRow("Call home", "8 pm"), TileRow("Read", "10 pm")))),
            tile("Weather", "weather", TileSize.Medium, TileContent.Value("19°", "Clear sky")),
            tile("Photos", "photo", TileSize.Medium, TileContent.Image(artwork, "Photos")),
        )
    }
    val apps = listOf("Browser", "Calculator", "Calendar", "Camera", "Clock", "Contacts", "Files", "Maps", "Messages", "Music", "Notes", "Phone", "Photos", "Settings").map(::app)
    val state by lazy { HomeState(tiles, byLetter(apps), apps.take(3)) }
}

class RecordingActions : HomeActions {
    val log = mutableListOf<String>()
    override fun open(id: TileId, from: Rect?) { log += "open ${id.packageName}" }
    override fun openPerson(person: Person) { log += "person ${person.name}" }
    override fun openSetting(setting: SettingEntry) { log += "setting ${setting.name}" }
    override fun searchWeb(text: String) { log += "web $text" }
    override fun openWallpaper() { log += "wallpaper" }
    override fun pin(id: TileId) { log += "pin ${id.packageName}" }
    override fun unpin(id: TileId) { log += "unpin ${id.packageName}" }
    override fun showInfo(id: TileId) { log += "info ${id.packageName}" }
    override fun uninstall(id: TileId) { log += "uninstall ${id.packageName}" }
    override fun place(spots: Map<TileId, Spot>) { log += "place ${spots.size}" }
    override fun resize(id: TileId) { log += "resize ${id.packageName}" }
    override fun change(id: TileId, change: (PinnedTile) -> PinnedTile) { log += "change ${id.packageName}: ${change(PinnedTile(id))}" }
}
