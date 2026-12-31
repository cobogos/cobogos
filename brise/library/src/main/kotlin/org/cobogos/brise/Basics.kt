package org.cobogos.brise

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Brise.tokens.typeBody,
    color: Color = LocalContentColor.current,
    align: TextAlign = TextAlign.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    BasicText(text, modifier, style.merge(color = color, textAlign = align), overflow = overflow, maxLines = maxLines)
}

/** Text in the Overline role, which is set in capitals. */
@Composable
fun Overline(text: String, modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    // The capitals are only drawn: a screen reader is given the words as they are written.
    Text(text.uppercase(), modifier.semantics { contentDescription = text }, Brise.tokens.typeOverline, color, maxLines = 1)
}

/** The side of the box every icon is drawn in, and the weight of its line there. */
private const val ICON_BOX = 24f
const val ICON_WEIGHT = 1.8f
const val ICON_WEIGHT_ON_TILE = 1.6f

/** An icon. Without a [label] it is decoration, and a screen reader passes over it. */
@Composable
fun Icon(
    icon: BriseIcon,
    modifier: Modifier = Modifier,
    label: String? = null,
    size: Dp = Brise.tokens.sizeIcon,
    weight: Float = ICON_WEIGHT,
    color: Color = LocalContentColor.current,
) {
    val path = remember(icon) { PathParser().parsePathString(icon.pathData).toPath() }
    val named = if (label == null) modifier else modifier.semantics { contentDescription = label }
    Canvas(named.size(size)) {
        scale(this.size.minDimension / ICON_BOX, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(weight, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

val BriseTokens.shapeSurface: Shape get() = RoundedCornerShape(radiusSurface)
val BriseTokens.shapeControl: Shape get() = RoundedCornerShape(radiusControl)
val BriseTokens.shapeInner: Shape get() = RoundedCornerShape(radiusInner)

/**
 * Tilt: the element leans in under the finger. With a keyboard, it is outlined when it has the focus.
 * There is no other sign of a touch.
 */
fun Modifier.pressable(
    onClick: () -> Unit,
    label: String? = null,
    role: Role? = Role.Button,
    enabled: Boolean = true,
    tile: Boolean = false,
    shape: Shape? = null,
    onHoldLabel: String? = null,
    onHold: (() -> Unit)? = null,
): Modifier = composed {
    val tokens = Brise.tokens
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val focused by interactions.collectIsFocusedAsState()
    val target = if (tile) tokens.motionPressScaleTile else tokens.motionPressScaleControl
    val scale by animateFloatAsState(if (pressed) target else 1f, tween(tokens.motionDurationTilt, easing = tokens.motionEasingStandard), label = "tilt")
    val outline = shape ?: tokens.shapeControl
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .then(if (focused) Modifier.border(tokens.borderWidth, tokens.colorTextPrimary, outline) else Modifier)
        .combinedClickable(
            interactionSource = interactions,
            indication = null,
            enabled = enabled,
            onClickLabel = label,
            role = role,
            onLongClickLabel = onHoldLabel,
            onLongClick = onHold,
            onClick = onClick,
        )
}
