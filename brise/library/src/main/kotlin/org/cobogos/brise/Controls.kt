package org.cobogos.brise

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** A button: filled for the action a screen asks for, outlined for any other. */
@Composable
fun Button(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, outlined: Boolean = false) {
    val tokens = Brise.tokens
    val color = if (outlined) tokens.colorTextPrimary else tokens.colorTextOnAccent
    val fill = if (outlined) {
        Modifier.border(tokens.borderWidth, tokens.colorBorder, tokens.shapeControl)
    } else {
        Modifier.background(tokens.colorAccentFill, tokens.shapeControl)
    }
    Box(
        modifier.pressable(onClick).then(fill).heightIn(min = tokens.sizeTouchTarget).padding(horizontal = tokens.space6),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = tokens.typeBodyStrong, color = color, maxLines = 1)
    }
}

/** A target with an icon alone. The [label] is what a screen reader says. */
@Composable
fun IconButton(icon: BriseIcon, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, outlined: Boolean = false, color: Color = LocalContentColor.current) {
    val tokens = Brise.tokens
    val box = if (!outlined) Modifier else Modifier
        .background(tokens.colorBackground.copy(alpha = tokens.surfaceScrim), tokens.shapeControl)
        .border(tokens.borderWidth, tokens.colorBorder, tokens.shapeControl)
    Box(modifier.pressable(onClick).then(box).size(tokens.sizeTouchTarget), contentAlignment = Alignment.Center) {
        Icon(icon, label = label, color = color)
    }
}

/** One value out of a few, every one of them in sight. */
@Composable
fun <T> Choice(options: List<Pair<T, String>>, chosen: T, onChoose: (T) -> Unit, modifier: Modifier = Modifier) {
    val tokens = Brise.tokens
    FlowRow(modifier.selectableGroup(), Arrangement.spacedBy(tokens.space2), Arrangement.spacedBy(tokens.space2)) {
        options.forEach { (value, name) ->
            val isChosen = value == chosen
            Box(
                Modifier
                    .semantics { selected = isChosen }
                    .pressable({ onChoose(value) }, role = Role.RadioButton)
                    .background(if (isChosen) tokens.colorAccentFill else Color.Transparent, tokens.shapeControl)
                    .border(tokens.borderWidth, if (isChosen) tokens.colorAccentFill else tokens.colorBorder, tokens.shapeControl)
                    .heightIn(min = tokens.sizeTouchTarget)
                    .padding(horizontal = tokens.space4),
                contentAlignment = Alignment.Center,
            ) {
                Text(name, color = if (isChosen) tokens.colorTextOnAccent else tokens.colorTextPrimary, maxLines = 1)
            }
        }
    }
}

/** Any number of values out of a few, in one row that they share evenly. Each has a letter or two, and its whole name for a screen reader. */
@Composable
fun <T> Several(options: List<Triple<T, String, String>>, chosen: Set<T>, onChange: (Set<T>) -> Unit, modifier: Modifier = Modifier) {
    val tokens = Brise.tokens
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(tokens.space2)) {
        options.forEach { (value, short, name) ->
            val isChosen = value in chosen
            Box(
                Modifier
                    .weight(1f)
                    .semantics { toggleableState = ToggleableState(isChosen); contentDescription = name }
                    .pressable({ onChange(if (isChosen) chosen - value else chosen + value) }, role = Role.Checkbox)
                    .background(if (isChosen) tokens.colorAccentFill else Color.Transparent, tokens.shapeControl)
                    .border(tokens.borderWidth, if (isChosen) tokens.colorAccentFill else tokens.colorBorder, tokens.shapeControl)
                    .heightIn(min = tokens.sizeTouchTarget),
                contentAlignment = Alignment.Center,
            ) {
                Text(short, color = if (isChosen) tokens.colorTextOnAccent else tokens.colorTextPrimary, maxLines = 1)
            }
        }
    }
}

/** A choice among colors. The name of each is what a screen reader says. */
@Composable
fun <T> Swatches(options: List<Triple<T, Color, String>>, chosen: T?, onChoose: (T) -> Unit, modifier: Modifier = Modifier) {
    val tokens = Brise.tokens
    FlowRow(modifier.selectableGroup(), Arrangement.spacedBy(tokens.space2), Arrangement.spacedBy(tokens.space2)) {
        options.forEach { (value, color, name) ->
            val isChosen = value == chosen
            Box(
                Modifier
                    .semantics { selected = isChosen; contentDescription = name }
                    .pressable({ onChoose(value) }, role = Role.RadioButton)
                    .background(color, tokens.shapeControl)
                    .border(tokens.borderWidth, if (isChosen) tokens.colorTextPrimary else Color.Transparent, tokens.shapeControl)
                    .size(tokens.sizeTouchTarget),
            )
        }
    }
}

/** A switch with its name beside it: the whole row is the target. */
@Composable
fun Toggle(text: String, on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val tokens = Brise.tokens
    val interactions = remember { MutableInteractionSource() }
    Row(
        modifier
            .toggleable(on, interactions, indication = null, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = tokens.sizeTouchTarget),
        Arrangement.spacedBy(tokens.space3),
        Alignment.CenterVertically,
    ) {
        Track(on, interactions)
        Text(text)
    }
}

/** A line of a list that is a switch: its name, what it does when the name does not say enough, and the switch at the end. */
@Composable
fun SwitchItem(title: String, on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, detail: String? = null) {
    val tokens = Brise.tokens
    val interactions = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(on, interactions, indication = null, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = tokens.sizeTouchTarget),
        Arrangement.spacedBy(tokens.space4),
        Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = tokens.typeTitle)
            if (detail != null) Text(detail, style = tokens.typeCaption, color = tokens.colorTextSecondary)
        }
        Track(on, interactions)
    }
}

/** A switch alone, where touching its name does something else. The [label] is what a screen reader says. */
@Composable
fun Switch(label: String, on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val tokens = Brise.tokens
    val interactions = remember { MutableInteractionSource() }
    Box(
        modifier
            .semantics { contentDescription = label }
            .toggleable(on, interactions, indication = null, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = tokens.sizeTouchTarget),
        contentAlignment = Alignment.Center,
    ) { Track(on, interactions) }
}

@Composable
private fun Track(on: Boolean, interactions: MutableInteractionSource) {
    val tokens = Brise.tokens
    val focused by interactions.collectIsFocusedAsState()
    val track by animateColorAsState(if (on) tokens.colorAccentFill else tokens.colorBorder, tween(tokens.motionDurationTilt, easing = tokens.motionEasingStandard), label = "track")
    val inset = (tokens.sizeToggleTrackHeight - tokens.sizeToggleThumb) / 2
    val travel = tokens.sizeToggleTrackWidth - tokens.sizeToggleThumb - inset * 2
    val thumb by animateDpAsState(if (on) travel else 0.dp, tween(tokens.motionDurationFlip, easing = tokens.motionEasingSettle), label = "thumb")
    val outline = if (focused) Modifier.border(tokens.borderWidth, tokens.colorTextPrimary, tokens.shapeControl) else Modifier
    Box(outline.background(track, tokens.shapeControl).size(tokens.sizeToggleTrackWidth, tokens.sizeToggleTrackHeight).padding(inset)) {
        Box(Modifier.offset(x = thumb).background(tokens.colorTextOnAccent, tokens.shapeInner).size(tokens.sizeToggleThumb))
    }
}

/** A value between 0 and 1, set by sliding. */
@Composable
fun Slider(value: Float, onChange: (Float) -> Unit, label: String, modifier: Modifier = Modifier) {
    val tokens = Brise.tokens
    val change by rememberUpdatedState(onChange)
    val thumb = tokens.sizeSliderThumb
    val thumbPixels = with(LocalDensity.current) { thumb.toPx() }
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    val width = remember { mutableIntStateOf(0) }
    Box(
        modifier
            .fillMaxWidth()
            .height(tokens.sizeTouchTarget)
            .onSizeChanged { width.intValue = it.width }
            .semantics {
                contentDescription = label
                setProgress { target -> change(target.coerceIn(0f, 1f)); true }
            }
            .progressSemantics(value.coerceIn(0f, 1f))
            .pointerInput(mirrored) {
                fun at(x: Float): Float {
                    val share = ((x - thumbPixels / 2) / (size.width - thumbPixels)).coerceIn(0f, 1f)
                    return if (mirrored) 1 - share else share
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    change(at(down.position.x))
                    horizontalDrag(down.id) { change(at(it.position.x)); it.consume() }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(tokens.sizeSlider).background(tokens.colorBorder, tokens.shapeInner))
        val travel = (width.intValue - thumbPixels).coerceAtLeast(0f)
        Box(
            Modifier
                .offset { IntOffset((travel * value.coerceIn(0f, 1f)).roundToInt(), 0) }
                .background(tokens.colorAccentFill, tokens.shapeInner)
                .size(thumb),
        )
    }
}

/** One line of text to write in. */
@Composable
fun Field(
    state: TextFieldState,
    hint: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    onEnter: (() -> Unit)? = null,
) {
    val tokens = Brise.tokens
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    BasicTextField(
        state,
        modifier.fillMaxWidth().semantics { contentDescription = hint },
        textStyle = tokens.typeBody.copy(color = tokens.colorTextPrimary),
        keyboardOptions = keyboard,
        onKeyboardAction = { default -> if (onEnter == null) default() else onEnter() },
        lineLimits = TextFieldLineLimits.SingleLine,
        interactionSource = interactions,
        cursorBrush = SolidColor(tokens.colorAccentText),
        decorator = { inner ->
            Box(
                Modifier
                    .background(tokens.colorBackground, tokens.shapeControl)
                    .border(tokens.borderWidth, if (focused) tokens.colorAccentText else tokens.colorBorder, tokens.shapeControl)
                    .heightIn(min = tokens.sizeTouchTarget)
                    .padding(horizontal = tokens.space3),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty()) Text(hint, color = tokens.colorTextSecondary, maxLines = 1)
                inner()
            }
        },
    )
}

/** A title with a value or a description below it, and an icon where the list has them. */
@Composable
fun ListItem(title: String, modifier: Modifier = Modifier, detail: String? = null, icon: BriseIcon? = null, onClick: (() -> Unit)? = null) {
    val tokens = Brise.tokens
    val target = if (onClick == null) Modifier else Modifier.pressable(onClick).defaultMinSize(minHeight = tokens.sizeTouchTarget)
    Row(modifier.fillMaxWidth().then(target), Arrangement.spacedBy(tokens.space4), Alignment.CenterVertically) {
        if (icon != null) Icon(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = tokens.typeTitle)
            if (detail != null) Text(detail, style = tokens.typeCaption, color = tokens.colorTextSecondary)
        }
    }
}

/** One action of a [CommandBar]. */
class Command(val icon: BriseIcon, val text: String, val onClick: () -> Unit)

/** The actions of a screen, at its bottom. With several, each label goes under its icon. */
@Composable
fun CommandBar(commands: List<Command>, modifier: Modifier = Modifier) {
    val tokens = Brise.tokens
    val stacked = commands.size > 2
    CompositionLocalProvider(LocalContentColor provides tokens.colorTextPrimary) {
        Row(
            modifier.fillMaxWidth().background(tokens.colorSurface).height(tokens.sizeCommandBar),
            if (stacked) Arrangement.SpaceEvenly else Arrangement.spacedBy(tokens.space6, Alignment.CenterHorizontally),
            Alignment.CenterVertically,
        ) {
            commands.forEach { command ->
                if (stacked) {
                    Column(
                        Modifier.pressable(command.onClick).defaultMinSize(tokens.sizeTouchTarget * 1.5f, tokens.sizeTouchTarget),
                        Arrangement.spacedBy(tokens.space1, Alignment.CenterVertically),
                        Alignment.CenterHorizontally,
                    ) {
                        Icon(command.icon)
                        Text(command.text, style = tokens.typeCaption, maxLines = 1)
                    }
                } else {
                    Row(
                        Modifier.pressable(command.onClick).heightIn(min = tokens.sizeTouchTarget).padding(horizontal = tokens.space4),
                        Arrangement.spacedBy(tokens.space2),
                        Alignment.CenterVertically,
                    ) {
                        Icon(command.icon)
                        Text(command.text, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** The card of a system question. Whoever shows it puts [Scrim] behind it. */
@Composable
fun Dialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, cancel: String, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = Brise.tokens
    Column(
        modifier.fillMaxWidth().background(tokens.colorSurface, tokens.shapeSurface).padding(tokens.space5),
        Arrangement.spacedBy(tokens.space3),
    ) {
        Text(title, style = tokens.typeTitle)
        Text(text, color = tokens.colorTextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.space2)) {
            Button(confirm, onConfirm, Modifier.weight(1f))
            Button(cancel, onCancel, Modifier.weight(1f), outlined = true)
        }
    }
}

/** Covers the screen so that it steps back behind a dialog. */
@Composable
fun Scrim(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val tokens = Brise.tokens
    Box(
        modifier
            .background(tokens.colorBackground.copy(alpha = tokens.surfaceScrim))
            // Nothing behind it can be touched.
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } }
            .padding(tokens.space5),
        contentAlignment = Alignment.Center,
    ) { content() }
}
