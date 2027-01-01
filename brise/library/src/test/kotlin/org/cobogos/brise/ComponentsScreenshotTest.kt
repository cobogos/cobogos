package org.cobogos.brise

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class ComponentsScreenshotTest(private val slug: String) {
    private val preferences = MATRIX.single { it.slug == slug }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun matrix() = MATRIX.map { arrayOf<Any>(it.slug) }
    }

    private fun capture(name: String, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/${name}_$slug.png") { BriseTheme(preferences, content) }

    @Test
    fun components() = capture("components") {
        val tokens = Brise.tokens
        Column(Modifier.fillMaxSize().background(tokens.colorBackground).padding(tokens.space5), Arrangement.spacedBy(tokens.space4)) {
            Row(horizontalArrangement = Arrangement.spacedBy(tokens.space2)) {
                Button("Allow", {})
                Button("Deny", {}, outlined = true)
                IconButton(BriseIcons.Search, "Search", {})
                IconButton(BriseIcons.Right, "All apps", {}, outlined = true)
            }
            Choice(CornerStyle.entries.map { it to it.name }, preferences.corner, {})
            Swatches(Accent.entries.map { Triple(it, BrisePreferences(accent = it).resolve().colorAccentFill, it.name) }, Accent.Cobogo, {})
            Toggle("Wi-Fi", true, {})
            Toggle("Bluetooth", false, {})
            Slider(0.85f, {}, "Tile Transparency")
            Field(TextFieldState(), "Search settings")
            ListItem("Network", detail = "Wi-Fi, mobile data, hotspot", icon = BriseIcons.Network, onClick = {})
            Dialog("Reset the Tile Grid?", "Your arrangement, sizes, and colors will be lost.", "Reset", {}, "Cancel", {})
            CommandBar(listOf(Command(BriseIcons.Close, "Clear all") {}))
            CommandBar(listOf(Command(BriseIcons.Personal, "Color") {}, Command(BriseIcons.Icon, "Icon") {}, Command(BriseIcons.Bolt, "Static") {}, Command(BriseIcons.Eyeoff, "Hide") {}))
        }
    }

    @Test
    fun blocks() = capture("blocks") {
        val tokens = Brise.tokens
        Column(Modifier.fillMaxSize().background(tokens.colorBackground)) {
            Column(Modifier.padding(tokens.space5), Arrangement.spacedBy(tokens.space4)) {
                Several(listOf("M", "T", "W", "T", "F", "S", "S").mapIndexed { index, day -> Triple(index, day, "Day $index") }, setOf(0, 2, 4), {})
                Row { Wheel(List(24) { "$it" }, 6, {}, "Hour"); Wheel(List(60) { "%02d".format(it) }, 30, {}, "Minute") }
                EmptyingBlock({ 0.6f }, Modifier.fillMaxWidth().height(tokens.sizeTouchTarget * 2)) { Text("3:20", style = tokens.typeDisplay.tabular) }
            }
            TakeOver("Alarm", "6:30", Modifier.weight(1f), top = tokens.space4, bottom = tokens.space4) { Answer("Stop", {}); Answer("Snooze", {}, plain = true) }
        }
    }

    @Test
    fun pivot() = capture("pivot") {
        Pivot("personalization", samplePivot(preferences), Modifier.background(Brise.tokens.colorBackground).padding(top = Brise.tokens.sizeStatusBar), above = "Settings")
    }
}

internal fun samplePivot(preferences: BrisePreferences = BrisePreferences()) = listOf(
    PivotSection(BriseIcons.Theme, "Theme") {
        Text("Theme", style = Brise.tokens.typeTitle)
        Choice(Theme.entries.map { it to it.name }, preferences.theme, {})
        repeat(20) { ListItem("Row $it", detail = "Detail") }
    },
    PivotSection(BriseIcons.Personal, "Colors") { Text("Accent", style = Brise.tokens.typeTitle) },
    PivotSection(BriseIcons.Home, "Home") { Text("Grid", style = Brise.tokens.typeTitle) },
    PivotSection(BriseIcons.Sound, "Sounds") { Text("Ringtone", style = Brise.tokens.typeTitle) },
)
