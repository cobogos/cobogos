package org.cobogos.home

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.BriseTheme
import org.cobogos.brise.MotionLevel
import org.cobogos.home.personal.PersonalizationScreen
import org.cobogos.home.personal.isHomeScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class PersonalizationTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = RuntimeEnvironment.getApplication()

    private fun show(onUseAsHome: (() -> Unit)?) = compose.setContent {
        BriseTheme(BrisePreferences(motion = MotionLevel.Reduced)) { PersonalizationScreen(BrisePreferences(), {}, {}, {}, onUseAsHome) }
    }

    @Test fun `another launcher in charge brings the way to change it`() {
        var asked = 0
        show { asked++ }
        compose.onNodeWithText("Use as home screen").performClick()
        assertEquals(1, asked)
    }

    @Test fun `once Home is in charge there is nothing to ask`() {
        show(null)
        compose.onAllNodesWithText("Use as home screen").assertCountEquals(0)
    }

    @Test fun `the phone says which launcher is in charge`() {
        for ((name, ours) in listOf("com.example.launcher" to false, context.packageName to true)) {
            val home = ResolveInfo().apply { activityInfo = ActivityInfo().apply { packageName = name; this.name = "Launcher" } }
            @Suppress("DEPRECATION")
            shadowOf(context.packageManager).setResolveInfosForIntent(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), listOf(home))
            assertEquals(name, ours, context.isHomeScreen())
        }
    }
}
