// Prints every Brise Token as Compose gives it, for every combination of preferences.
// Compiled and read by tools/tokens/check_compose.py.

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import java.lang.reflect.Modifier
import org.cobogos.brise.Accent
import org.cobogos.brise.BriseTokens
import org.cobogos.brise.CornerStyle
import org.cobogos.brise.GridDensity
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Theme

private val font = FontFamily.SansSerif

private fun text(value: Any?): String = when (value) {
    is Long -> "%08X".format(Color(value.toULong()).toArgb())        // how a Color is stored
    is TextStyle -> listOf(
        value.fontSize.value, value.fontSize.isSp, value.fontWeight?.weight, value.letterSpacing.value,
        value.letterSpacing.isSp, value.lineHeight.value, value.lineHeight.isEm, value.fontFamily === font,
    ).joinToString(",")
    is CubicBezierEasing -> listOf("a", "b", "c", "d").joinToString(",") { name ->
        CubicBezierEasing::class.java.getDeclaredField(name).also { it.isAccessible = true }.get(value).toString()
    }
    else -> value.toString()
}

fun main() {
    val fields = BriseTokens::class.java.declaredFields.filter { !Modifier.isStatic(it.modifiers) }
    fields.forEach { it.isAccessible = true }
    for (accent in Accent.entries) for (theme in Theme.entries) for (corner in CornerStyle.entries)
        for (density in GridDensity.entries) for (motion in MotionLevel.entries) {
            val tokens = BriseTokens(font, accent = accent, theme = theme, corner = corner, density = density, motion = motion)
            for (field in fields) println("$accent|$theme|$corner|$density|$motion|${field.name}|${text(field.get(tokens))}")
        }
}
