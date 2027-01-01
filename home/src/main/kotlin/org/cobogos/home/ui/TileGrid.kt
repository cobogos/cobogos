package org.cobogos.home.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcon
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.Icon
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.pressable
import org.cobogos.brise.shapeControl
import org.cobogos.brise.shapeSurface
import org.cobogos.home.R
import org.cobogos.home.grid.Cell
import org.cobogos.home.grid.TileId
import org.cobogos.home.grid.mosaicOf
import org.cobogos.home.grid.units

/** Which Tile is held. While one is, the grid is in Arrangement Mode. */
@Stable
class ArrangementState {
    var held by mutableStateOf<TileId?>(null)
    var dragged by mutableStateOf<TileId?>(null)
        internal set
    val active: Boolean get() = held != null

    fun leave() {
        held = null
        dragged = null
    }
}

/** Compose measures the distance of its camera in units of 72 dp. */
private const val CAMERA_UNIT = 72f

/** A control sits on the corner of its Tile with this much of it outside. */
private const val CONTROL_OUTSIDE = 0.4f

/** How close to the top or bottom of the screen a dragged Tile makes the grid scroll, in Small tiles. */
private const val EDGE = 0.75f
private const val SCROLL_PER_SECOND = 8f

@Composable
fun TileGrid(
    tiles: List<TileModel>,
    arrangement: ArrangementState,
    motion: TileMotion,
    scroll: ScrollState,
    onOpen: (TileId, Rect) -> Unit,
    onMove: (TileId, onto: TileId) -> Unit,
    onUnpin: (TileId) -> Unit,
    onResize: (TileId) -> Unit,
    onLetGo: () -> Unit,
    modifier: Modifier = Modifier,
    viewport: Int = 0,
    above: Dp = 0.dp,
    onPlaced: (Map<TileId, Cell>) -> Unit = {},
) = BoxWithConstraints(modifier.fillMaxWidth()) {
    val tokens = Brise.tokens
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val units = tokens.density.units
    val gap = with(density) { tokens.tileGap.toPx() }
    val unit = (constraints.maxWidth - gap * (units - 1)) / units
    val mosaic = remember(tiles.map { it.pinned.size }, units) { mosaicOf(tiles.map { it.pinned.size }, units) }

    fun rectOf(cell: Cell): Rect {
        val left = cell.column * (unit + gap)
        val top = cell.row * (unit + gap)
        return Rect(left, top, left + cell.across * unit + (cell.across - 1) * gap, top + cell.down * unit + (cell.down - 1) * gap)
    }
    val places = tiles.indices.associate { tiles[it].pinned.id to mosaic.cells[it] }
    val currentPlaces by rememberUpdatedState(places)
    val move by rememberUpdatedState(onMove)
    var finger by remember { mutableStateOf(Offset.Zero) }
    var grip by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(places) { onPlaced(places) }

    // Whichever Tile is under the finger makes room, once the finger rests there or lets go: a Tile on its way
    // to somewhere else disturbs none of those it passes. A Tile that made room is not asked again until the finger
    // leaves it, or two Tiles of different sizes would keep trading places under a still finger.
    var passed by remember { mutableStateOf<TileId?>(null) }
    var restedAt by remember { mutableStateOf(Offset.Zero) }
    fun makeRoom() {
        val dragged = arrangement.dragged ?: return
        val under = currentPlaces.entries.find { (id, cell) -> id != dragged && rectOf(cell).contains(finger) }?.key
        if (under != null && under != passed) move(dragged, under)
        passed = under
    }
    fun moveFinger(to: Offset, slop: Float) {
        finger = to
        if ((to - restedAt).getDistance() > slop) restedAt = to
        if (passed?.let { currentPlaces[it] }?.let { rectOf(it).contains(to) } == false) passed = null
    }
    val rest by rememberUpdatedState(tokens.motionDurationRest)
    LaunchedEffect(arrangement) {
        snapshotFlow { restedAt to arrangement.dragged }.collectLatest { (_, dragged) ->
            if (dragged == null) return@collectLatest
            delay(rest.toLong())
            makeRoom()
        }
    }

    // Holding a Tile brings the Command Bar, and the page gets shorter: the Tile and its controls must not end up under it.
    val resting = arrangement.held.takeIf { arrangement.dragged == null }
    LaunchedEffect(resting, viewport, mosaic) {
        val cell = currentPlaces[resting] ?: return@LaunchedEffect
        if (viewport == 0) return@LaunchedEffect
        val end = with(density) { (above + tokens.sizeTileControl * CONTROL_OUTSIDE).toPx() } + rectOf(cell).bottom
        val hidden = end - scroll.value - viewport
        if (hidden <= 0) return@LaunchedEffect
        if (tokens.motion == MotionLevel.Reduced) scroll.scrollBy(hidden) else scroll.animateScrollBy(hidden)
    }

    // Near the top or the bottom of the screen the grid scrolls along with the Tile.
    val towards by remember(unit, viewport) {
        derivedStateOf {
            val inView = finger.y - scroll.value
            when {
                arrangement.dragged == null -> 0
                inView < unit * EDGE -> -1
                viewport > 0 && inView > viewport - unit * EDGE -> 1
                else -> 0
            }
        }
    }
    if (towards != 0) {
        LaunchedEffect(towards) {
            var last = withFrameNanos { it }
            do {
                val now = withFrameNanos { it }
                val moved = scroll.scrollBy(towards * unit * SCROLL_PER_SECOND * (now - last) / 1e9f)
                last = now
                moveFinger(finger + Offset(0f, moved), 0f)
            } while (moved != 0f)
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(with(density) { (mosaic.rows * unit + (mosaic.rows - 1).coerceAtLeast(0) * gap).toDp() })
            // Dragging. It listens before the Tiles and the scroll do, and takes over once a Tile is held.
            .pointerInput(unit, gap) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val start = down.position
                    val (id, cell) = currentPlaces.entries.find { rectOf(it.value).contains(start) } ?: return@awaitEachGesture
                    try {
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Initial).changes.find { it.id == down.id } ?: break
                            if (change.changedToUp()) {
                                // The end of a drag is not a tap.
                                if (arrangement.dragged != null) {
                                    makeRoom()
                                    change.consume()
                                }
                                break
                            }
                            if (!arrangement.active) continue
                            if (arrangement.dragged == null) {
                                if ((change.position - start).getDistance() < viewConfiguration.touchSlop) continue
                                arrangement.held = id
                                arrangement.dragged = id
                                passed = null
                                restedAt = start
                                grip = start - rectOf(cell).topLeft
                            }
                            // A scroll moves the grid under a still finger, so positions are the grid's own.
                            if (change.positionChange() != Offset.Zero || finger == Offset.Zero) moveFinger(change.position, viewConfiguration.touchSlop)
                            change.consume()
                        }
                    } finally {
                        arrangement.dragged = null
                    }
                }
            },
    ) {
        val cutOut = LocalTileWindow.current != null
        tiles.forEachIndexed { index, model ->
            val id = model.pinned.id
            key(id) {
                val rect = rectOf(mosaic.cells[index])
                val isHeld = arrangement.held == id
                val isDragged = arrangement.dragged == id
                val target = if (isDragged) (finger - grip) else rect.topLeft
                val timing = tween<IntOffset>(tokens.motionDurationFlip, easing = tokens.motionEasingStandard)
                val place by animateIntOffsetAsState(
                    IntOffset(target.x.roundToInt(), target.y.roundToInt()),
                    if (isDragged || tokens.motion == MotionLevel.Reduced) snap() else timing,
                    label = "place",
                )
                val presence by animateFloatAsState(if (arrangement.active && !isHeld) tokens.tileReceded else 1f, tween(tokens.motionDurationFlip, easing = tokens.motionEasingStandard), label = "recede")
                val lift by animateFloatAsState(if (isHeld) tokens.tileLift else 1f, tween(tokens.motionDurationTilt, easing = tokens.motionEasingStandard), label = "lift")
                val width = with(density) { rect.width.toDp() }
                val height = with(density) { rect.height.toDp() }
                Box(
                    Modifier
                        .zIndex(if (isDragged) 2f else if (isHeld) 1f else 0f)
                        .offset { place }
                        .size(width, height)
                        .graphicsLayer {
                            val turned = motion.turned(id, tokens)
                            alpha = presence * (1 - turned)
                            // In a layer of its own a Tile could not cut through to the wallpaper. Without one it is also cheaper.
                            if (cutOut) compositingStrategy = CompositingStrategy.ModulateAlpha
                            if (tokens.motion == MotionLevel.Full && turned > 0f) {
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                cameraDistance = tokens.motionTurnstilePerspective.value / CAMERA_UNIT
                                rotationY = -tokens.motionTurnstileAngle * turned
                                translationX = -place.x * turned
                            } else {
                                scaleX = lift
                                scaleY = lift
                            }
                        },
                ) {
                    HoldableTile(model, isHeld, arrangement, onOpen = { onOpen(id, rect) }, onUnpin = { onUnpin(id) }, onResize = { onResize(id) }, onLetGo = onLetGo) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        arrangement.held = id
                    }
                    if (isHeld && !isDragged) {
                        val outside = tokens.sizeTileControl * CONTROL_OUTSIDE
                        // Beside the edge of the screen there is less room than that.
                        val aside = if (mosaic.cells[index].right == units) tokens.space1 else outside
                        TileControl(BriseIcons.Unpin, stringResource(R.string.unpin_named, model.app.name), { onUnpin(id) }, Modifier.align(Alignment.TopEnd).offset(aside, -outside))
                        TileControl(BriseIcons.Resize, stringResource(R.string.resize_named, model.app.name), { onResize(id) }, Modifier.align(Alignment.BottomEnd).offset(aside, outside))
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldableTile(
    model: TileModel,
    isHeld: Boolean,
    arrangement: ArrangementState,
    onOpen: () -> Unit,
    onUnpin: () -> Unit,
    onResize: () -> Unit,
    onLetGo: () -> Unit,
    onHold: () -> Unit,
) {
    val tokens = Brise.tokens
    val arrange = stringResource(R.string.arrange)
    val unpin = stringResource(R.string.unpin)
    val resize = stringResource(R.string.resize)
    val outline = if (isHeld) Modifier.border(tokens.borderWidth, tokens.colorTextPrimary, tokens.shapeSurface).padding(tokens.borderWidth * 2) else Modifier
    val seen = LocalTilesLive.current
    CompositionLocalProvider(LocalTilesLive provides remember(seen, arrangement) { { !arrangement.active && seen() } }, LocalTileActionsOn provides !arrangement.active) {
        TileView(
            model,
            Modifier
                .semantics {
                    contentDescription = model.app.name
                    selected = isHeld
                    // What holding and dragging give a finger, a screen reader is given as actions.
                    customActions = listOf(
                        CustomAccessibilityAction(unpin) { onUnpin(); true },
                        CustomAccessibilityAction(resize) { onResize(); true },
                    )
                }
                .pressable(
                    onClick = { if (!arrangement.active) onOpen() else if (!isHeld) onLetGo() },
                    tile = true,
                    shape = tokens.shapeSurface,
                    onHoldLabel = arrange,
                    onHold = onHold,
                )
                .then(outline),
        )
    }
}

@Composable
private fun TileControl(icon: BriseIcon, label: String, onClick: () -> Unit, modifier: Modifier) {
    val tokens = Brise.tokens
    Box(
        modifier.pressable(onClick).background(tokens.colorTextPrimary, tokens.shapeControl).size(tokens.sizeTileControl),
        Alignment.Center,
    ) { Icon(icon, label = label, size = tokens.space5, color = tokens.colorBackground) }
}
