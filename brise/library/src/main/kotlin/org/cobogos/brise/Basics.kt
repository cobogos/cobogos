package org.cobogos.brise

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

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

/** How finely a title is measured when it does not fit. It is a precision, not a size. */
private val FIT_STEP = 1.sp // rule: not a type size

/** One line in the Display role that always fits: it steps down, never below the Pivot size. */
@Composable
fun FittedText(text: String, modifier: Modifier = Modifier, color: Color = LocalContentColor.current, align: TextAlign = TextAlign.Unspecified) {
    val tokens = Brise.tokens
    BasicText(
        text,
        modifier,
        tokens.typeDisplay.merge(color = color, textAlign = align),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(tokens.typePivot.fontSize, tokens.typeDisplay.fontSize, FIT_STEP),
    )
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
    val path = icon.path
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
@Composable
fun Modifier.pressable(
    onClick: () -> Unit,
    label: String? = null,
    role: Role? = Role.Button,
    enabled: Boolean = true,
    tile: Boolean = false,
    shape: Shape? = null,
    onHoldLabel: String? = null,
    onHold: (() -> Unit)? = null,
): Modifier {
    val tokens = Brise.tokens
    val scale = if (tile) tokens.motionPressScaleTile else tokens.motionPressScaleControl
    return combinedClickable(
        // With no source of its own, Compose makes the Tilt only when the element is first touched or focused.
        interactionSource = null,
        indication = Tilt(scale, tokens.motionDurationTilt, tokens.motionEasingStandard, tokens.borderWidth, tokens.colorTextPrimary, shape ?: tokens.shapeControl),
        enabled = enabled,
        onClickLabel = label,
        role = role,
        onLongClickLabel = onHoldLabel,
        onLongClick = onHold,
        onClick = onClick,
    )
}

private data class Tilt(val scale: Float, val duration: Int, val easing: Easing, val outline: Dp, val color: Color, val shape: Shape) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = TiltNode(interactionSource, this)
}

private class TiltNode(private val interactions: InteractionSource, private val tilt: Tilt) : Modifier.Node(), DrawModifierNode {
    private val scale = Animatable(1f)
    private var presses by mutableIntStateOf(0)
    private var focuses by mutableIntStateOf(0)

    override fun onAttach() {
        coroutineScope.launch {
            interactions.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> presses++
                    is PressInteraction.Release, is PressInteraction.Cancel -> presses--
                    is FocusInteraction.Focus -> focuses++
                    is FocusInteraction.Unfocus -> focuses--
                }
            }
        }
        coroutineScope.launch {
            snapshotFlow { presses > 0 }.collectLatest { scale.animateTo(if (it) tilt.scale else 1f, tween(tilt.duration, easing = tilt.easing)) }
        }
    }

    override fun ContentDrawScope.draw() {
        val by = scale.value
        if (by == 1f) face() else scale(by) { this@draw.face() }
    }

    private fun ContentDrawScope.face() {
        drawContent()
        if (focuses == 0) return
        val width = tilt.outline.toPx()
        // A line is drawn on both sides of its path, so the path is half of it inside.
        inset(width / 2) { drawOutline(tilt.shape.createOutline(size, layoutDirection, this), tilt.color, style = Stroke(width)) }
    }
}
