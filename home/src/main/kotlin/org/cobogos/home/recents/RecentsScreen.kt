package org.cobogos.home.recents

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.Command
import org.cobogos.brise.CommandBar
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Text
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pressable
import org.cobogos.brise.shapeSurface
import org.cobogos.home.R
import org.cobogos.home.ui.AppSymbolView

/** How far up a card is dragged, as a share of its height, before letting go closes the app. */
private const val CLOSE_AT = 0.25f

/** How far a closed card goes, as a share of its height. */
private const val CLOSED_AT = 0.6f

/** The row while it opens, rests, and gives way to the app that was chosen. */
private enum class Stage { Arriving, Still, Leaving }

/**
 * Multitasking: a row of cards, swiped sideways. Opened [fromApp], it rests on the app before the
 * one that was on screen, so that opening it and tapping goes back and forth between the last two.
 */
@Composable
fun RecentsScreen(
    tasks: List<RecentTask>,
    fromApp: Boolean,
    canSplit: Boolean,
    onOpen: (RecentTask) -> Unit,
    onClose: (RecentTask) -> Unit,
    onCloseAll: () -> Unit,
    onInfo: (RecentTask) -> Unit,
    onSplit: (first: RecentTask, second: RecentTask) -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
    onNear: (RecentTask, Boolean) -> Unit = { _, _ -> },
) {
    val tokens = Brise.tokens
    val scope = rememberCoroutineScope()
    var held by remember { mutableStateOf<Int?>(null) }
    // The first of two apps to share the screen, while the second is being chosen.
    var splitting by remember { mutableStateOf<RecentTask?>(null) }
    // The tasks come a moment after the screen, so the row is placed when they are there.
    val row = remember(tasks.isEmpty()) { LazyListState((tasks.size - if (fromApp) 2 else 1).coerceAtLeast(0)) }
    val clock = remember { Animatable(0f) }
    var stage by remember { mutableStateOf(if (tokens.motion == MotionLevel.Reduced) Stage.Still else Stage.Arriving) }
    var chosen by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(tasks.isEmpty()) {
        if (stage != Stage.Arriving || tasks.isEmpty()) return@LaunchedEffect
        val length = tokens.motionDurationShrink + tokens.motionDurationFeatherStep * tasks.size
        clock.animateTo(length.toFloat(), tween(length, easing = LinearEasing))
        stage = Stage.Still
    }
    fun open(task: RecentTask) {
        if (stage == Stage.Leaving) return
        scope.launch {
            if (tokens.motion == MotionLevel.Full) {
                chosen = tasks.indexOf(task)
                clock.snapTo(0f)
                stage = Stage.Leaving
                clock.animateTo(tokens.motionDurationShrink.toFloat(), tween(tokens.motionDurationShrink, easing = LinearEasing))
            }
            onOpen(task)
        }
    }
    BackHandler { if (held != null) held = null else if (splitting != null) splitting = null else tasks.lastOrNull()?.takeIf { fromApp }?.let(::open) ?: onLeave() }

    Column(modifier.fillMaxSize().background(tokens.colorBackground)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) { detectTapGestures { held = null; splitting = null } }, Alignment.Center) {
            val screen = maxWidth / (maxHeight + tokens.space8)
            if (tasks.isEmpty()) {
                Text(stringResource(R.string.no_recent_apps), color = tokens.colorTextSecondary)
            } else {
                LazyRow(
                    Modifier.fillMaxWidth(),
                    row,
                    PaddingValues(horizontal = (maxWidth - tokens.sizeTaskCardWidth) / 2),
                    horizontalArrangement = Arrangement.spacedBy(tokens.space4),
                    verticalAlignment = Alignment.CenterVertically,
                    flingBehavior = rememberSnapFlingBehavior(row),
                ) {
                    itemsIndexed(tasks, key = { _, task -> task.id }) { index, task ->
                        DisposableEffect(task.id) {
                            onNear(task, true)
                            onDispose { onNear(task, false) }
                        }
                        val isHeld = held == task.id
                        val presence by animateFloatAsState(if (held != null && !isHeld || splitting == task) tokens.tileReceded else 1f, tween(tokens.motionDurationTilt, easing = tokens.motionEasingStandard), label = "recede")
                        TaskCard(
                            task,
                            screen,
                            isHeld,
                            onTap = {
                                val first = splitting
                                if (first != null) { if (first != task) onSplit(first, task) } else if (held != null) held = task.id else open(task)
                            },
                            onHold = { if (splitting == null) held = task.id },
                            onClose = { if (isHeld) held = null; onClose(task) },
                            // Feather: the newest arrives first. On leaving, those on each side of the chosen one move away from it.
                            Modifier.animateItem().graphicsLayer {
                                fun along(delay: Int) = tokens.motionEasingStandard.transform(((clock.value - delay) / tokens.motionDurationShrink).coerceIn(0f, 1f))
                                val far = tokens.motionDistanceArrive.toPx()
                                val going = chosen ?: index
                                val share = when (stage) {
                                    Stage.Still -> 0f
                                    Stage.Arriving -> 1 - along((tasks.lastIndex - index) * tokens.motionDurationFeatherStep)
                                    Stage.Leaving -> along(0)
                                }
                                alpha = presence * if (stage == Stage.Leaving && index == going) 1f else 1 - share
                                if (stage == Stage.Leaving && index == going) {
                                    // The chosen card grows towards the whole screen.
                                    val whole = this@BoxWithConstraints.maxWidth / tokens.sizeTaskCardWidth
                                    transformOrigin = TransformOrigin.Center
                                    scaleX = 1 + (whole - 1) * share
                                    scaleY = scaleX
                                } else {
                                    translationX = if (stage == Stage.Leaving && index > going) far * share else -far * share
                                }
                            },
                        )
                    }
                }
            }
        }
        val task = tasks.find { it.id == held }
        if (task != null) {
            CommandBar(listOfNotNull(
                Command(BriseIcons.About, stringResource(R.string.app_info)) { held = null; onInfo(task) },
                if (canSplit && tasks.size > 1) Command(BriseIcons.Split, stringResource(R.string.split_screen)) { held = null; splitting = task } else null,
            ))
        } else if (splitting != null) {
            Box(Modifier.fillMaxWidth().background(tokens.colorSurface).height(tokens.sizeTouchTarget + tokens.space5), Alignment.Center) {
                Text(stringResource(R.string.choose_other))
            }
        } else if (tasks.isNotEmpty()) {
            CommandBar(listOf(Command(BriseIcons.Close, stringResource(R.string.close_all), onCloseAll)))
        }
        Spacer(Modifier.fillMaxWidth().background(tokens.colorSurface).height(pageBottom()))
    }
}

@Composable
private fun TaskCard(task: RecentTask, screen: Float, isHeld: Boolean, onTap: () -> Unit, onHold: () -> Unit, onClose: () -> Unit, modifier: Modifier) {
    val tokens = Brise.tokens
    val haptics = LocalHapticFeedback.current
    val lift by animateFloatAsState(if (isHeld) tokens.tileLift else 1f, tween(tokens.motionDurationTilt, easing = tokens.motionEasingStandard), label = "lift")
    var pulled by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableStateOf(1) }
    val open = stringResource(R.string.open_named, task.app.name)
    val close = stringResource(R.string.close)
    Column(modifier.width(tokens.sizeTaskCardWidth), Arrangement.spacedBy(tokens.space2)) {
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.space2), verticalAlignment = Alignment.CenterVertically) {
            AppSymbolView(task.app, tokens.space5)
            Text(task.app.name, style = tokens.typeCaption, maxLines = 1)
        }
        Box(
            Modifier
                .graphicsLayer {
                    translationY = pulled
                    alpha = 1 - (-pulled / (height * CLOSED_AT)).coerceIn(0f, 1f)
                    scaleX = lift
                    scaleY = lift
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .onSizeChanged { height = it.height }
                .draggable(
                    rememberDraggableState { by -> pulled = (pulled + by).coerceAtMost(0f) },
                    Orientation.Vertical,
                    onDragStopped = {
                        val timing = tween<Float>(if (tokens.motion == MotionLevel.Reduced) 0 else tokens.motionDurationFlip, easing = tokens.motionEasingStandard)
                        if (-pulled > height * CLOSE_AT) {
                            animate(pulled, -height * CLOSED_AT, animationSpec = timing) { value, _ -> pulled = value }
                            onClose()
                        } else {
                            animate(pulled, 0f, animationSpec = timing) { value, _ -> pulled = value }
                        }
                    },
                )
                .semantics {
                    contentDescription = open
                    selected = isHeld
                    customActions = listOf(CustomAccessibilityAction(close) { onClose(); true })
                }
                .pressable(onTap, tile = true, shape = tokens.shapeSurface, onHoldLabel = stringResource(R.string.options), onHold = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onHold()
                })
                .fillMaxWidth()
                .aspectRatio(screen)
                .clip(tokens.shapeSurface)
                .background(tokens.colorSurface)
                .border(if (isHeld) tokens.borderWidth else tokens.borderHairline, if (isHeld) tokens.colorTextPrimary else tokens.colorBorder, tokens.shapeSurface),
            Alignment.Center,
        ) {
            val snapshot = task.snapshot
            if (snapshot != null) Image(snapshot.asImageBitmap(), null, Modifier.fillMaxSize(), Alignment.TopCenter, ContentScale.Crop)
            else AppSymbolView(task.app, tokens.sizeTouchTarget)
        }
    }
}
