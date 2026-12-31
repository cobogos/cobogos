package org.cobogos.home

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

        override fun setDark(dark: Boolean) {
            this.dark = dark
        }

        override fun setOverlay(name: String, on: Boolean) {
            calls += name
            if (name == refused) throw SecurityException("not allowed")
            if (on) this.on += name else this.on -= name
        }
    }

    private fun follow(check: (MutableStateFlow<BrisePreferences>, FakePlatform) -> Unit) = runTest(UnconfinedTestDispatcher()) {
        val preferences = MutableStateFlow(BrisePreferences())
        val platform = FakePlatform()
        backgroundScope.launch { platform.follow(preferences) }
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
        assertEquals(setOf("org.cobogos.overlay.framework.accent_jade") + listOf("framework", "systemui", "settings", "permissions").map { "org.cobogos.overlay.$it.corner_classic" }, platform.on)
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
        assertEquals(listOf("framework", "systemui", "settings").map { "org.cobogos.overlay.$it.corner_classic" }.toSet(), platform.on)
        preferences.value = BrisePreferences(accent = Accent.Jade)
        assertEquals(setOf("org.cobogos.overlay.framework.accent_jade"), platform.on)
    }

    @Test
    fun whatDoesNotConcernAndroidLeavesItAlone() = follow { preferences, platform ->
        platform.calls.clear()
        preferences.value = BrisePreferences(density = GridDensity.Six)
        assertEquals(emptyList<String>(), platform.calls)
    }
}
