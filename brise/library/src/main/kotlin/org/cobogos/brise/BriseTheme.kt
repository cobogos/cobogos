package org.cobogos.brise

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** Where the wallpaper is seen on the Tile Grid: behind the Tiles and around them, or only through them. */
enum class WallpaperPlace { Behind, Inside }

/** The choices of the user that apply to the whole system. The defaults are the factory's. */
@Immutable
data class BrisePreferences(
    val theme: Theme = Theme.Dark,
    val corner: CornerStyle = CornerStyle.Modern,
    val accent: Accent = Accent.Cobogo,
    val density: GridDensity = GridDensity.Four,
    val motion: MotionLevel = MotionLevel.Full,
    /** Null means the factory value. */
    val tileOpacity: Float? = null,
    /** Null means the factory value. Android draws the Action Center, so no token follows it. */
    val actionCenterOpacity: Float? = null,
    val wallpaperPlace: WallpaperPlace = WallpaperPlace.Behind,
    /** [tileOpacity] while the wallpaper is inside the Tiles. Null means the factory value. */
    val tileOpacityInside: Float? = null,
)

/** Source Sans 3, in the three weights Brise uses. */
val BriseFontFamily: FontFamily = FontFamily(
    Font(R.font.source_sans_3_light, FontWeight.Light),
    Font(R.font.source_sans_3_regular, FontWeight.Normal),
    Font(R.font.source_sans_3_semibold, FontWeight.SemiBold),
)

fun BrisePreferences.resolve(fontFamily: FontFamily = BriseFontFamily): BriseTokens {
    val factory = BriseTokens(fontFamily, accent = accent, theme = theme, corner = corner, density = density, motion = motion)
    val opacity = if (wallpaperPlace == WallpaperPlace.Inside) tileOpacityInside ?: factory.tileOpacityInside else tileOpacity ?: return factory
    return BriseTokens(fontFamily, opacity.coerceIn(0f, 1f), accent, theme, corner, density, motion)
}

private val LocalBriseTokens = staticCompositionLocalOf<BriseTokens> { error("BriseTheme is missing") }

/** The color text and icons take unless they are given one. */
val LocalContentColor = compositionLocalOf<Color> { error("BriseTheme is missing") }

object Brise {
    val tokens: BriseTokens
        @Composable @ReadOnlyComposable get() = LocalBriseTokens.current
}

/** Everything drawn inside follows the user's preferences. */
@Composable
fun BriseTheme(preferences: BrisePreferences = BrisePreferences(), content: @Composable () -> Unit) {
    val tokens = remember(preferences) { preferences.resolve() }
    val platform = LocalViewConfiguration.current
    val hold = tokens.motionDurationHold.toLong()
    // Compose drops every touch in progress when this object changes, so it must outlive a change of
    // preference: dragging the Tile Transparency changes one at each step.
    val viewConfiguration = remember(platform, hold) {
        object : ViewConfiguration by platform {
            override val longPressTimeoutMillis = hold
        }
    }
    val selection = remember(tokens) {
        TextSelectionColors(tokens.colorAccentText, tokens.colorAccentFill.copy(alpha = tokens.tileReceded))
    }
    CompositionLocalProvider(
        LocalBriseTokens provides tokens,
        LocalContentColor provides tokens.colorTextPrimary,
        LocalViewConfiguration provides viewConfiguration,
        LocalTextSelectionColors provides selection,
        content = content,
    )
}
