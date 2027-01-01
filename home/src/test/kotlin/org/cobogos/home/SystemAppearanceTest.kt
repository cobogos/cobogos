package org.cobogos.home

import android.app.UiModeManager
import android.content.res.Configuration
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.cobogos.brise.Accent
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.CornerStyle
import org.cobogos.brise.GridDensity
import org.cobogos.brise.Theme
import org.cobogos.home.system.Platform
import org.cobogos.home.system.everyOverlay
import org.cobogos.home.system.follow
import org.cobogos.home.system.followOpacity
import org.cobogos.home.system.followTheme
import org.cobogos.home.system.isDark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SystemAppearanceTest {
    private class FakePlatform : Platform {
        var dark: Boolean? = null
        val on = mutableSetOf<String>()
        val calls = mutableListOf<String>()
        var refused = ""
        var answer: () -> RuntimeException = { SecurityException("not allowed") }
        val opacities = mutableListOf<Int>()

        override fun setDark(dark: Boolean) {
            this.dark = dark
        }

        override fun setActionCenterOpacity(percent: Int) {
            opacities += percent
        }

        override fun setOverlay(name: String, on: Boolean) {
            calls += name
            if (name == refused) throw answer()
            if (on) this.on += name else this.on -= name
        }
    }

    private fun follow(check: (MutableStateFlow<BrisePreferences>, FakePlatform) -> Unit) = runTest(UnconfinedTestDispatcher()) {
        val preferences = MutableStateFlow(BrisePreferences())
        val platform = FakePlatform()
        backgroundScope.launch { platform.follow(preferences) }
        backgroundScope.launch { platform.followOpacity(preferences) }
        check(preferences, platform)
    }

    @Test
    fun theFactoryLookNeedsNoOverlay() = follow { _, platform ->
        assertEquals(true, platform.dark)
        assertEquals(emptySet<String>(), platform.on)
    }

    @Test
    fun oneOverlayPerChoiceIsOn() = follow { preferences, platform ->
        preferences.value = BrisePreferences(theme = Theme.Light, accent = Accent.Mata, corner = CornerStyle.Classic)
        preferences.value = preferences.value.copy(accent = Accent.Jade)
        assertEquals(false, platform.dark)
        assertEquals(setOf("org.cobogos.overlay.framework.accent_jade") + listOf("framework", "systemui", "settings", "keyboard", "permissions", "setup").map { "org.cobogos.overlay.$it.corner_classic" }, platform.on)
    }

    @Test
    fun everyOverlayOfTheImageIsKnown() {
        val apps = File("../brise/platform").listFiles { file -> file.isDirectory }!!
        assertEquals(apps.flatMap { app -> File(app, "overlays").list()!!.map { "org.cobogos.overlay.${app.name}.$it" } }.toSet(), everyOverlay)
    }

    @Test
    fun theNewOverlayGoesOnFirst() = follow { preferences, platform ->
        preferences.value = BrisePreferences(accent = Accent.Mata)
        platform.calls.clear()
        preferences.value = BrisePreferences(accent = Accent.Jade)
        assertTrue(platform.calls.first().endsWith("accent_jade"))
    }

    @Test
    fun anOverlayAndroidRefusesDoesNotStopTheOthers() = follow { preferences, platform ->
        platform.refused = "org.cobogos.overlay.permissions.corner_classic"
        preferences.value = BrisePreferences(corner = CornerStyle.Classic)
        assertEquals(listOf("framework", "systemui", "settings", "keyboard", "setup").map { "org.cobogos.overlay.$it.corner_classic" }.toSet(), platform.on)
        preferences.value = BrisePreferences(accent = Accent.Jade)
        assertEquals(setOf("org.cobogos.overlay.framework.accent_jade"), platform.on)
    }

    @Test
    fun anOverlayTheImageDoesNotHaveDoesNotStopTheOthers() = follow { preferences, platform ->
        platform.answer = { IllegalArgumentException("Unable to retrieve overlay information") }
        platform.refused = "org.cobogos.overlay.keyboard.corner_classic"
        preferences.value = BrisePreferences(corner = CornerStyle.Classic)
        assertTrue("org.cobogos.overlay.setup.corner_classic" in platform.on)
    }

    @Test
    fun theActionCenterFollowsItsOpacityWithinItsLimits() = follow { preferences, platform ->
        listOf(0.9f, 0.901f, 0.2f, null).forEach { preferences.value = BrisePreferences(actionCenterOpacity = it) }
        assertEquals(listOf(100, 90, 86, 100), platform.opacities)
        assertEquals(everyOverlay.size, platform.calls.size)
    }

    @Test
    fun theThemeChosenOutsideHomeBecomesTheChoiceOfHome() = runTest(UnconfinedTestDispatcher()) {
        val store = object : PreferenceStore {
            override val preferences = MutableStateFlow(BrisePreferences(accent = Accent.Jade))
            override fun change(change: (BrisePreferences) -> BrisePreferences) {
                preferences.value = change(preferences.value)
            }
        }
        val platform = FakePlatform()
        // Light was chosen in the setup wizard, before Home first ran.
        val phoneIsDark = MutableStateFlow(false)
        backgroundScope.launch { store.followTheme(phoneIsDark) }
        backgroundScope.launch { platform.follow(store.preferences) }
        assertEquals(BrisePreferences(theme = Theme.Light, accent = Accent.Jade), store.preferences.value)
        assertEquals(false, platform.dark)
        phoneIsDark.value = true
        assertEquals(Theme.Dark, store.preferences.value.theme)
        assertEquals(true, platform.dark)
    }

    @Test
    fun aScheduledThemeIsDarkWhenTheScreenIs() {
        assertEquals(listOf(true, false), listOf(UiModeManager.MODE_NIGHT_YES, UiModeManager.MODE_NIGHT_NO).map { isDark(it, Configuration.UI_MODE_NIGHT_UNDEFINED) })
        // The mode that was asked for wins over the screen, which changes a moment later.
        assertEquals(true, isDark(UiModeManager.MODE_NIGHT_YES, Configuration.UI_MODE_NIGHT_NO))
        assertEquals(true, isDark(UiModeManager.MODE_NIGHT_AUTO, Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL))
        assertEquals(false, isDark(UiModeManager.MODE_NIGHT_CUSTOM, Configuration.UI_MODE_NIGHT_NO))
    }

    @Test
    fun whatDoesNotConcernAndroidLeavesItAlone() = follow { preferences, platform ->
        platform.calls.clear()
        preferences.value = BrisePreferences(density = GridDensity.Six)
        assertEquals(emptyList<String>(), platform.calls)
    }
}
