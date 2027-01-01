package org.cobogos.brise

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a touch and the focus look like, read from what is drawn. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h760dp-xhdpi")
class TiltTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var view: View
    private lateinit var input: InputModeManager
    private val face = Color.Red
    private val outline = BrisePreferences(corner = CornerStyle.Classic).resolve().colorTextPrimary

    private fun show() = compose.setContent {
        BriseTheme(BrisePreferences(corner = CornerStyle.Classic)) {
            view = LocalView.current
            input = LocalInputModeManager.current
            Box(Modifier.testTag("it").pressable({}).background(face).size(100.dp))
        }
    }

    /** The color in the middle of the left edge. The element is 200 pixels wide. */
    private fun edge(): Int = compose.runOnIdle {
        val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        picture.getPixel(1, 100)
    }

    @Test
    fun `it leans in under the finger and comes back`() {
        show()
        assertEquals(face.toArgb(), edge())
        compose.onNodeWithTag("it").performTouchInput { down(center) }
        assertNotEquals("the edge moved inwards", face.toArgb(), edge())
        compose.onNodeWithTag("it").performTouchInput { up() }
        assertEquals(face.toArgb(), edge())
    }

    @Test
    fun `a touch that is taken away leaves nothing behind`() {
        show()
        compose.onNodeWithTag("it").performTouchInput { down(center) }
        edge()
        compose.onNodeWithTag("it").performTouchInput { cancel() }
        assertEquals(face.toArgb(), edge())
    }

    @Test
    fun `with a keyboard it is outlined when it has the focus`() {
        show()
        compose.runOnIdle { input.requestInputMode(InputMode.Keyboard) }
        compose.onNodeWithTag("it").performSemanticsAction(SemanticsActions.RequestFocus)
        assertEquals(outline.toArgb(), edge())
    }
}
