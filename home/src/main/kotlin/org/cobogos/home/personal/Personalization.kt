package org.cobogos.home.personal

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kotlin.math.roundToInt
import org.cobogos.brise.Accent
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.Button
import org.cobogos.brise.Choice
import org.cobogos.brise.CornerStyle
import org.cobogos.brise.Dialog
import org.cobogos.brise.GridDensity
import org.cobogos.brise.ListItem
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Pivot
import org.cobogos.brise.PivotSection
import org.cobogos.brise.Slider
import org.cobogos.brise.Swatches
import org.cobogos.brise.Text
import org.cobogos.brise.Theme
import org.cobogos.brise.WallpaperPlace
import org.cobogos.brise.pageTop
import org.cobogos.home.HomeApplication
import org.cobogos.home.R
import org.cobogos.home.ui.HomeTheme
import org.cobogos.home.ui.fill
import org.cobogos.home.ui.properName

/** The first category of Settings. It is Home's own, so upstream Settings carries no patch for it. */
class PersonalizationActivity : ComponentActivity() {
    private var inCharge by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val home = application as HomeApplication
        setContent {
            HomeTheme {
                val preferences by home.preferences.preferences.collectAsState()
                PersonalizationScreen(preferences, home.preferences::change, onWallpaper = ::chooseWallpaper, onReset = home.model::reset, onUseAsHome = if (inCharge) null else ::chooseHome, inImage = home.inImage)
            }
        }
    }

    /** The choice is made in Android's own Settings, so it is read again on the way back. */
    override fun onResume() {
        super.onResume()
        inCharge = isHomeScreen()
    }

    private fun chooseWallpaper() = startActivity(Intent(Intent.ACTION_SET_WALLPAPER))

    private fun chooseHome() = try {
        startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
    }
}

/** Whether the home button of the phone opens this app. In the image it always does. */
internal fun Context.isHomeScreen(): Boolean =
    packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == packageName

@Composable
fun PersonalizationScreen(
    preferences: BrisePreferences,
    onChange: ((BrisePreferences) -> BrisePreferences) -> Unit,
    onWallpaper: () -> Unit,
    onReset: () -> Unit,
    onUseAsHome: (() -> Unit)? = null,
    /** Whether Home is part of the system, and so changes the look of what Android draws. */
    inImage: Boolean = false,
    pages: PagerState = rememberPagerState { 3 },
) {
    val tokens = Brise.tokens
    var asking by remember { mutableStateOf(false) }

    @Composable
    fun Setting(title: String, detail: String? = null, control: @Composable () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(tokens.space2)) {
        Text(title, style = tokens.typeTitle)
        if (detail != null) Text(detail, style = tokens.typeCaption, color = tokens.colorTextSecondary)
        control()
    }

    /** The user sets how transparent something is, from none to the most Brise allows. The tokens hold how opaque it is. */
    @Composable
    fun Transparency(title: String, share: Float, onChange: (Float) -> Unit) =
        Setting(title, stringResource(R.string.percent, (share * 100).roundToInt())) { Slider(share, onChange, title) }

    Box(Modifier.fillMaxSize().background(tokens.colorBackground)) {
        Pivot(stringResource(R.string.personalization_title), modifier = Modifier.padding(top = pageTop()), above = stringResource(R.string.settings), state = pages, sections = listOf(
            PivotSection(BriseIcons.Theme, stringResource(R.string.theme)) {
                if (onUseAsHome != null) {
                    Setting(stringResource(R.string.home_screen), stringResource(R.string.home_screen_detail)) { Button(stringResource(R.string.use_as_home), onUseAsHome) }
                }
                Setting(stringResource(R.string.theme)) {
                    Choice(listOf(Theme.Dark to stringResource(R.string.dark), Theme.Light to stringResource(R.string.light)), preferences.theme, { choice -> onChange { it.copy(theme = choice) } })
                }
                if (inImage) {
                    val least = tokens.actionCenterOpacityLeast
                    val panel = (preferences.actionCenterOpacity ?: tokens.actionCenterOpacity).coerceIn(least, 1f)
                    Transparency(stringResource(R.string.action_center_transparency), (1 - panel) / (1 - least)) { share ->
                        onChange { it.copy(actionCenterOpacity = 1 - share * (1 - least)) }
                    }
                }
                Setting(stringResource(R.string.corner_style)) {
                    Choice(listOf(CornerStyle.Classic to stringResource(R.string.classic), CornerStyle.Soft to stringResource(R.string.soft), CornerStyle.Modern to stringResource(R.string.modern)), preferences.corner, { choice -> onChange { it.copy(corner = choice) } })
                }
                Setting(stringResource(R.string.motion)) {
                    Choice(listOf(MotionLevel.Full to stringResource(R.string.full), MotionLevel.Reduced to stringResource(R.string.reduced)), preferences.motion, { choice -> onChange { it.copy(motion = choice) } })
                }
            },
            PivotSection(BriseIcons.Personal, stringResource(R.string.colors)) {
                Setting(stringResource(R.string.accent), preferences.accent.properName) {
                    Swatches(Accent.entries.map { Triple(it, it.fill(), it.properName) }, preferences.accent, { choice -> onChange { it.copy(accent = choice) } })
                }
            },
            PivotSection(BriseIcons.Home, stringResource(R.string.app_name)) {
                Setting(stringResource(R.string.grid_density)) {
                    Choice(listOf(GridDensity.Four to stringResource(R.string.four), GridDensity.Six to stringResource(R.string.six)), preferences.density, { choice -> onChange { it.copy(density = choice) } })
                }
                Transparency(stringResource(R.string.tile_transparency), 1 - tokens.tileOpacity) { share ->
                    onChange { if (it.wallpaperPlace == WallpaperPlace.Inside) it.copy(tileOpacityInside = 1 - share) else it.copy(tileOpacity = 1 - share) }
                }
                Setting(stringResource(R.string.wallpaper_place)) {
                    Choice(listOf(WallpaperPlace.Behind to stringResource(R.string.behind_tiles), WallpaperPlace.Inside to stringResource(R.string.inside_tiles)), preferences.wallpaperPlace, { choice -> onChange { it.copy(wallpaperPlace = choice) } })
                }
                ListItem(stringResource(R.string.wallpaper), detail = stringResource(R.string.wallpaper_detail), onClick = onWallpaper)
                ListItem(stringResource(R.string.reset_grid), detail = stringResource(R.string.reset_grid_detail)) { asking = true }
            },
        ))
        if (asking) {
            Dialog(stringResource(R.string.reset_grid_ask), stringResource(R.string.reset_grid_warning), stringResource(R.string.reset), { asking = false; onReset() }, stringResource(R.string.cancel), { asking = false })
        }
    }
}
