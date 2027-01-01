package org.cobogos.home.ui

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.cobogos.brise.Accent
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcon
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.BrisePreferences
import org.cobogos.brise.GridDensity
import org.cobogos.brise.ICON_WEIGHT_ON_TILE
import org.cobogos.brise.Icon
import org.cobogos.brise.LocalContentColor
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Text
import org.cobogos.brise.pressable
import org.cobogos.brise.resolve
import org.cobogos.brise.shapeControl
import org.cobogos.brise.shapeInner
import org.cobogos.brise.shapeSurface
import org.cobogos.home.apps.App
import org.cobogos.home.apps.AppSymbol
import org.cobogos.home.grid.PinnedTile
import org.cobogos.home.grid.actionLimit
import org.cobogos.home.grid.drawnTemplate
import org.cobogos.home.grid.lineLimit
import org.cobogos.home.grid.rowLimit
import org.cobogos.tiles.TileAction
import org.cobogos.tiles.TileActionIcon
import org.cobogos.tiles.TileContent
import org.cobogos.tiles.TileSize
import org.cobogos.tiles.TileTemplate

/** Everything a Tile is drawn from. */
@Stable
data class TileModel(val pinned: PinnedTile, val app: App, val content: TileContent = TileContent.Icon)

/** The name as it is written. In code it goes without its accents. */
val Accent.properName: String get() = when (this) {
    Accent.Cobogo -> "Cobogó"
    Accent.Acai -> "Açaí"
    Accent.Ipe -> "Ipê"
    Accent.Mare -> "Maré"
    else -> name
}

fun Accent.fill(): Color = BrisePreferences(accent = this).resolve().colorAccentFill

/** The Brise icon with this name, as it is saved in a Tile. */
fun briseIcon(name: String?): BriseIcon? = BriseIcons.all.find { it.name == name }

/** How much larger than its role the count and the value of a Tile are drawn (docs/brise/typography.md). */
private const val COUNT_SCALE = 2.2f
private const val VALUE_SCALE = 2f
private const val ACTION_FILL = 0.18f
private const val TRACK_FILL = 0.3f

/** How long each line of a Text Tile stays before the Tile turns over. */
private const val FLIP_EVERY = 5_000L

/**
 * Whether the Tiles are seen and at rest. While they are not, they hold still. It is a question, asked only
 * by what moves in a Tile: as a plain value, every Tile would be composed again each time Home comes back,
 * in the first frames of the Turnstile.
 */
val LocalTilesLive = staticCompositionLocalOf<() -> Boolean> { { true } }

/** While the grid is being arranged the actions of the Tiles do nothing. */
val LocalTileActionsOn = compositionLocalOf { true }

/** Runs [block] while the Tiles are seen and at rest, from its start each time. */
@Composable
private fun WhileLive(vararg keys: Any?, block: suspend () -> Unit) {
    val live = LocalTilesLive.current
    LaunchedEffect(live, *keys) { snapshotFlow(live).collectLatest { if (it) block() } }
}

/** Set when the wallpaper is inside the Tiles: how dark it is there. Null when it is behind them. */
val LocalTileWindow = compositionLocalOf<Float?> { null }

/** A [tint] over a black of this strength, as the one color that looks the same, so that it takes one draw and not two. */
internal fun over(scrim: Float, tint: Color): Color {
    val alpha = 1 - (1 - tint.alpha) * (1 - scrim)
    val share = if (alpha == 0f) 0f else tint.alpha / alpha
    return Color(tint.red * share, tint.green * share, tint.blue * share, alpha)
}

/**
 * Cuts the Tile out of what Home drew behind it, so that the wallpaper, which is under the window of Home, is
 * seen there, and colors it. The picture is never read, copied, or moved. Why it is done like this, and not in
 * the other ways there are, is in docs/brise/tile-grid.md.
 */
private fun Modifier.window(shape: Shape, scrim: Float, tint: Color) = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val color = over(scrim, tint)
    onDrawBehind {
        drawOutline(outline, Color.Black, blendMode = BlendMode.DstOut) // rule: only its alpha counts, it is never seen
        drawOutline(outline, color)
    }
}

/** One Tile, filling the place it is given. Arranging is the grid's business, not the Tile's. */
@Composable
fun TileView(model: TileModel, modifier: Modifier = Modifier) {
    val tokens = Brise.tokens
    val tile = model.pinned
    val template = drawnTemplate(tile, model.content, tokens.density)
    val fill = (tile.color?.fill() ?: tokens.colorAccentFill).copy(alpha = tokens.tileOpacity)
    CompositionLocalProvider(LocalContentColor provides tokens.colorTextOnAccent) {
        val window = LocalTileWindow.current
        val surface = if (window == null) Modifier.clip(tokens.shapeSurface).background(fill) else Modifier.window(tokens.shapeSurface, window, fill).clip(tokens.shapeSurface)
        Box(modifier.fillMaxSize().then(surface)) {
            val inset = Modifier.fillMaxSize().padding(if (tile.size == TileSize.Small) tokens.space2 else tokens.tilePadding)
            when (val content = if (template == TileTemplate.Icon) TileContent.Icon else model.content) {
                TileContent.Icon -> IconTile(model, inset)
                is TileContent.Count -> CountTile(model, content, inset)
                is TileContent.Text -> TextTile(model, content, inset)
                is TileContent.Value -> ValueTile(model, content, inset)
                is TileContent.Image -> ImageTile(model, content, inset)
                is TileContent.Media -> MediaTile(model, content, inset)
                is TileContent.Progress -> ProgressTile(model, content, inset)
                is TileContent.Rows -> RowsTile(model, content, inset)
            }
        }
    }
}

/** An app's symbol, or the Brise icon the user chose for it. */
@Composable
fun AppSymbolView(app: App, size: Dp, modifier: Modifier = Modifier, chosen: String? = null, weight: Float = ICON_WEIGHT_ON_TILE) {
    val icon = briseIcon(chosen)
    if (icon != null) {
        Icon(icon, modifier, size = size, weight = weight)
        return
    }
    when (val symbol = app.symbol) {
        null -> Icon(BriseIcons.Grid, modifier, size = size, weight = weight)
        is AppSymbol.Monochrome -> DrawableImage(symbol.drawable, size, modifier, ColorFilter.tint(LocalContentColor.current))
        is AppSymbol.Color -> DrawableImage(symbol.drawable, size, modifier.clip(Brise.tokens.shapeInner), null)
    }
}

@Composable
private fun DrawableImage(drawable: android.graphics.drawable.Drawable, size: Dp, modifier: Modifier, filter: ColorFilter?) {
    val pixels = with(androidx.compose.ui.platform.LocalDensity.current) { size.roundToPx() }.coerceAtLeast(1)
    val bitmap = remember(drawable, pixels) { drawable.toBitmap(pixels, pixels).asImageBitmap() }
    Image(bitmap, contentDescription = null, modifier.size(size), colorFilter = filter)
}

@Composable
private fun BoxScope.Footer(model: TileModel, count: Int = 0) {
    val tokens = Brise.tokens
    Row(Modifier.align(Alignment.BottomStart).fillMaxWidth(), Arrangement.spacedBy(tokens.space2), Alignment.Bottom) {
        Text(model.app.name, Modifier.weight(1f), tokens.typeCaption, maxLines = 1)
        if (count > 0 && !model.pinned.hidesContent) {
            Text(countText(count), style = tokens.typeDisplay.copy(fontSize = tokens.typeCaption.fontSize * COUNT_SCALE, letterSpacing = 0.em), maxLines = 1)
        }
    }
}

/** A count longer than two digits says nothing more by being exact. */
internal fun countText(count: Int) = if (count > 99) "99+" else count.toString()

@Composable
private fun IconTile(model: TileModel, modifier: Modifier) = Box(modifier) {
    AppSymbolView(model.app, Brise.tokens.sizeTileIcon, Modifier.align(Alignment.Center), model.pinned.icon)
    if (model.pinned.size != TileSize.Small) Footer(model)
}

@Composable
private fun CountTile(model: TileModel, content: TileContent.Count, modifier: Modifier) = Box(modifier) {
    val tokens = Brise.tokens
    AppSymbolView(model.app, tokens.sizeTileIcon, Modifier.align(Alignment.Center), model.pinned.icon)
    if (model.pinned.size != TileSize.Small) {
        Footer(model, content.count)
    } else if (!model.pinned.hidesContent) {
        Text(countText(content.count), Modifier.align(Alignment.TopEnd), tokens.typeCaption.copy(fontWeight = tokens.typeBodyStrong.fontWeight), maxLines = 1)
    }
}

@Composable
private fun TextTile(model: TileModel, content: TileContent.Text, modifier: Modifier) = Box(modifier) {
    val tokens = Brise.tokens
    val limit = lineLimit(model.pinned.size, tokens.density).coerceAtLeast(1)
    var first by remember(content.lines) { mutableIntStateOf(0) }
    if (content.lines.size > limit) {
        WhileLive(content.lines, limit) {
            while (true) {
                delay(FLIP_EVERY)
                first = (first + 1) % content.lines.size
            }
        }
    }
    if (!model.pinned.hidesContent) {
        val timing = tween<Float>(tokens.motionDurationFlip, easing = tokens.motionEasingStandard)
        AnimatedContent(
            first,
            transitionSpec = {
                val turn = tokens.motion == MotionLevel.Full
                if (turn) (fadeIn(timing) + scaleIn(timing, initialScale = tokens.motionPressScaleTile)) togetherWith (fadeOut(timing) + scaleOut(timing, targetScale = tokens.motionPressScaleTile))
                else fadeIn(timing) togetherWith fadeOut(timing)
            },
            label = "flip",
        ) { at ->
            Column(verticalArrangement = Arrangement.spacedBy(tokens.space1)) {
                val turned = content.lines.drop(at) + content.lines.take(at)
                turned.take(limit).forEach { Text(it, style = tokens.typeCaption, maxLines = 2) }
            }
        }
    }
    Footer(model, content.count)
}

@Composable
private fun ValueTile(model: TileModel, content: TileContent.Value, modifier: Modifier) = Box(modifier) {
    val tokens = Brise.tokens
    val small = model.pinned.size == TileSize.Small
    val text = countdown(content.endsAt) ?: content.value
    if (small) {
        if (model.pinned.hidesContent) {
            AppSymbolView(model.app, tokens.sizeTileIcon, Modifier.align(Alignment.Center), model.pinned.icon)
        } else {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text, style = tokens.typeTitle.copy(fontWeight = tokens.typeDisplay.fontWeight), maxLines = 1)
                Text(content.label.ifEmpty { model.app.name }, style = tokens.typeCaption, maxLines = 1)
            }
        }
        return@Box
    }
    val wide = model.pinned.size == TileSize.Wide
    val limit = actionLimit(TileTemplate.Value, model.pinned.size, tokens.density)
    Column(verticalArrangement = Arrangement.spacedBy(tokens.space2)) {
        if (!model.pinned.hidesContent) {
            Column {
                Text(text, style = tokens.typeTitle.copy(fontSize = tokens.typeTitle.fontSize * VALUE_SCALE, fontWeight = tokens.typeDisplay.fontWeight, lineHeight = tokens.typeDisplay.lineHeight), maxLines = 1)
                Text(content.label, style = tokens.typeCaption, maxLines = 1)
            }
        }
        if (!wide) Actions(content.actions, limit)
    }
    // Under the value a Wide Tile has no room for a target of the right size. Beside it there is.
    if (wide) Actions(content.actions, limit, Modifier.align(Alignment.CenterEnd))
    // At six units across there is room for the label or the name, and the label says more.
    if (tokens.density == GridDensity.Four || content.label.isEmpty()) Footer(model)
}

/** What is left until [endsAt], counted by the system so that the app need not publish every second. */
@Composable
private fun countdown(endsAt: Long?): String? {
    if (endsAt == null) return null
    var now by remember(endsAt) { mutableLongStateOf(System.currentTimeMillis()) }
    WhileLive(endsAt) {
        now = System.currentTimeMillis()
        while (now < endsAt) {
            delay((endsAt - now - 1) % DateUtils.SECOND_IN_MILLIS + 1)
            now = System.currentTimeMillis()
        }
    }
    return spellLeft(endsAt - now)
}

/** Time left as Clock writes it: "4:32", and not "04:32". What has just started shows all of its length. */
internal fun spellLeft(left: Long): String =
    DateUtils.formatElapsedTime((left.coerceAtLeast(0) + DateUtils.SECOND_IN_MILLIS - 1) / DateUtils.SECOND_IN_MILLIS).removePrefix("0")

@Composable
private fun ImageTile(model: TileModel, content: TileContent.Image, modifier: Modifier) = Box(Modifier.fillMaxSize()) {
    if (model.pinned.hidesContent) {
        IconTile(model, modifier)
        return@Box
    }
    val tokens = Brise.tokens
    Image(remember(content.image) { content.image.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    if (model.pinned.size != TileSize.Small) {
        // The words sit on a flat band, so that they read over any picture.
        Text(
            content.caption ?: model.app.name,
            Modifier.align(Alignment.BottomStart).fillMaxWidth().background(tokens.colorNeutralBlack.copy(alpha = tokens.tileScrim)).padding(horizontal = tokens.tilePadding, vertical = tokens.space2),
            tokens.typeCaption,
            maxLines = 1,
        )
    }
}

@Composable
private fun Artwork(content: TileContent.Media, modifier: Modifier) {
    val tokens = Brise.tokens
    val artwork = content.artwork
    if (artwork != null) {
        Image(remember(artwork) { artwork.asImageBitmap() }, null, modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier.background(LocalContentColor.current.copy(alpha = ACTION_FILL)), Alignment.Center) { Icon(BriseIcons.Music, size = tokens.sizeTileIcon, weight = ICON_WEIGHT_ON_TILE) }
    }
}

@Composable
private fun MediaTile(model: TileModel, content: TileContent.Media, modifier: Modifier) {
    val tokens = Brise.tokens
    val size = model.pinned.size
    val hidden = model.pinned.hidesContent
    val limit = actionLimit(TileTemplate.Media, size, tokens.density)

    @Composable
    fun Words() {
        if (hidden) return
        Text(content.title, maxLines = 1)
        if (size != TileSize.Wide || tokens.density == GridDensity.Four) Text(content.artist, style = tokens.typeCaption, maxLines = 1)
    }
    when (size) {
        TileSize.Large -> Column(modifier, Arrangement.spacedBy(tokens.space2)) {
            if (!hidden) Artwork(content, Modifier.weight(1f).fillMaxWidth().clip(tokens.shapeInner))
            Words()
            MediaActions(content, limit)
        }
        TileSize.Wide -> Row(modifier, Arrangement.spacedBy(tokens.tilePadding)) {
            if (!hidden) Artwork(content, Modifier.fillMaxHeight().aspectRatio(1f).clip(tokens.shapeInner))
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Words()
                Box(Modifier.weight(1f))
                MediaActions(content, limit)
            }
        }
        // The artwork fills the Tile, with one action over it.
        else -> Box(Modifier.fillMaxSize()) {
            if (!hidden) Artwork(content, Modifier.fillMaxSize())
            Box(modifier) { MediaActions(content, limit, Modifier.align(Alignment.BottomStart).background(tokens.colorNeutralBlack.copy(alpha = tokens.tileScrim), tokens.shapeControl)) }
        }
    }
}

/** With room for fewer than an app declares, what stays is play or pause, then next. */
internal fun mediaActions(actions: List<TileAction>, limit: Int): List<TileAction> {
    if (actions.size <= limit) return actions
    val order = listOf(TileActionIcon.Play, TileActionIcon.Pause, TileActionIcon.Next, TileActionIcon.Previous, null)
    val kept = actions.sortedBy { order.indexOf(it.icon) }.take(limit)
    return actions.filter { it in kept }
}

@Composable
private fun MediaActions(content: TileContent.Media, limit: Int, modifier: Modifier = Modifier) = Actions(mediaActions(content.actions, limit), limit, modifier)

@Composable
private fun ProgressTile(model: TileModel, content: TileContent.Progress, modifier: Modifier) = Column(modifier, Arrangement.spacedBy(Brise.tokens.space1)) {
    val tokens = Brise.tokens
    if (!model.pinned.hidesContent) {
        Text(content.label, maxLines = 1)
        Text(content.step, style = tokens.typeCaption, maxLines = 1)
    }
    Box(Modifier.fillMaxWidth().height(tokens.space1).clip(tokens.shapeInner).background(LocalContentColor.current.copy(alpha = TRACK_FILL))) {
        Box(Modifier.fillMaxWidth(content.progress.coerceIn(0f, 1f)).fillMaxHeight().background(LocalContentColor.current))
    }
    Box(Modifier.weight(1f).fillMaxWidth()) {
        val limit = actionLimit(TileTemplate.Progress, model.pinned.size, tokens.density)
        if (content.actions.isEmpty() || limit == 0) Footer(model) else Actions(content.actions, limit, Modifier.align(Alignment.BottomStart))
    }
}

@Composable
private fun RowsTile(model: TileModel, content: TileContent.Rows, modifier: Modifier) = Box(modifier) {
    val tokens = Brise.tokens
    if (!model.pinned.hidesContent) {
        Column(verticalArrangement = Arrangement.spacedBy(tokens.space2)) {
            content.rows.take(rowLimit(model.pinned.size, tokens.density)).forEach { row ->
                Column {
                    Text(row.title, maxLines = 1)
                    Text(row.detail, style = tokens.typeCaption, maxLines = 1)
                }
            }
        }
    }
    // A wide Tile has no room for the name under its two rows.
    if (model.pinned.size == TileSize.Large || model.pinned.hidesContent) Footer(model)
}

@Composable
private fun Actions(actions: List<TileAction>, limit: Int, modifier: Modifier = Modifier) {
    if (actions.isEmpty() || limit == 0) return
    val tokens = Brise.tokens
    Row(modifier, Arrangement.spacedBy(tokens.space1)) {
        actions.take(limit).forEach { action ->
            val icon = when (action.icon) {
                TileActionIcon.Play -> BriseIcons.Play
                TileActionIcon.Pause -> BriseIcons.Pause
                TileActionIcon.Previous -> BriseIcons.Prev
                TileActionIcon.Next -> BriseIcons.Next
                null -> null
            }
            Box(
                Modifier
                    .pressable({ action.send() }, label = action.label, enabled = LocalTileActionsOn.current)
                    .background(LocalContentColor.current.copy(alpha = ACTION_FILL), tokens.shapeControl)
                    .heightIn(min = tokens.sizeTouchTarget)
                    .widthIn(min = tokens.sizeTouchTarget)
                    .padding(horizontal = tokens.space2),
                Alignment.Center,
            ) {
                if (icon != null) Icon(icon, label = action.label, weight = ICON_WEIGHT_ON_TILE)
                else Text(action.label, style = tokens.typeCaption, align = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

private fun TileAction.send() = try {
    intent?.send()
} catch (_: android.app.PendingIntent.CanceledException) {
    // The app withdrew it. The Tile changes when the app publishes again.
}
