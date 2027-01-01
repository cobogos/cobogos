package org.cobogos.home

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.WindowCompat
import org.cobogos.brise.Brise
import org.cobogos.home.ui.HomeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SystemBarsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the color Home gives the navigation buttons stays when the phone changes its theme`() {
        val window = compose.activity.window
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        fun colors() = compose.runOnIdle { bars.isAppearanceLightStatusBars to bars.isAppearanceLightNavigationBars }
        compose.setContent {
            HomeTheme {
                LaunchedEffect(Brise.tokens.theme) {
                    bars.isAppearanceLightStatusBars = true
                    bars.isAppearanceLightNavigationBars = false
                }
            }
        }
        assertEquals(true to false, colors())
        for (night in listOf(Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES)) {
            // As Android tells a window whose activity handles the change itself, as Home does.
            val changed = Configuration(compose.activity.resources.configuration).apply { uiMode = night or Configuration.UI_MODE_TYPE_NORMAL }
            compose.runOnUiThread { window.decorView.dispatchConfigurationChanged(changed) }
            assertEquals(true to false, colors())
        }
    }
}
