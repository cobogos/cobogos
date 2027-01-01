package org.cobogos.brise

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** How many lines of a wheel are in sight, and how much of the height of its type each one takes. */
private const val WHEEL_LINES = 3
private const val WHEEL_LINE = 1.5f

/** How much of the Accent is left where a block was emptied, over black. */
private const val EMPTIED = 0.45f

/** What is darker than the Accent on a page in the Accent: this much black over it. */
private const val ON_ACCENT = 0.18f

/** The quiet fill of what can be touched on a page in the Accent. */
val BriseTokens.fillQuietOnAccent: Color get() = colorNeutralBlack.copy(alpha = ON_ACCENT)

/** Numbers as wide as each other, so that nothing moves as they change. */
val TextStyle.tabular: TextStyle get() = copy(fontFeatureSettings = "tnum")

/** The Display role made larger, for the one number a screen is about. */
val BriseTokens.typeNumber: TextStyle get() = typeDisplay.copy(fontSize = typeDisplay.fontSize * WHEEL_LINE).tabular

/** One value out of many, turned with the finger. The chosen one is in the middle. */
@Composable
fun Wheel(values: List<String>, chosen: Int, onChoose: (Int) -> Unit, label: String, modifier: Modifier = Modifier) {
    val tokens = Brise.tokens
    val line = with(LocalDensity.current) { (tokens.typeDisplay.fontSize * WHEEL_LINE).toDp() }
    val list = rememberLazyListState(chosen)
    val scope = rememberCoroutineScope()
    val choose by rememberUpdatedState(onChoose)
    val middle by remember(values.size) {
        derivedStateOf {
            val height = list.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: return@derivedStateOf chosen
            (list.firstVisibleItemIndex + (list.firstVisibleItemScrollOffset / height.toFloat()).roundToInt()).coerceIn(values.indices)
        }
    }
    LaunchedEffect(list) { snapshotFlow { middle }.collect { choose(it) } }
    LazyColumn(
        modifier
            .height(line * WHEEL_LINES)
            // What is above and below the chosen one fades out.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val edge = tokens.colorNeutralBlack
                drawRect(Brush.verticalGradient(0f to Color.Transparent, 1f / WHEEL_LINES to edge, 1 - 1f / WHEEL_LINES to edge, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
            }
            .clearAndSetSemantics {
                contentDescription = label
                stateDescription = values[middle]
                progressBarRangeInfo = ProgressBarRangeInfo(middle.toFloat(), 0f..(values.size - 1f).coerceAtLeast(1f), (values.size - 2).coerceAtLeast(0))
                setProgress { target -> scope.launch { list.scrollToItem(target.roundToInt().coerceIn(values.indices)) }; true }
            },
        list,
        PaddingValues(vertical = line),
        horizontalAlignment = Alignment.CenterHorizontally,
        flingBehavior = rememberSnapFlingBehavior(list),
    ) {
        items(values.size) { index ->
            Box(
                Modifier.height(line).pressable({ scope.launch { if (tokens.motion == MotionLevel.Reduced) list.scrollToItem(index) else list.animateScrollToItem(index) } }, role = null).padding(horizontal = tokens.space3),
                contentAlignment = Alignment.Center,
            ) {
                Text(values[index], style = tokens.typeDisplay.tabular, color = if (index == middle) tokens.colorTextPrimary else tokens.colorTextSecondary, maxLines = 1)
            }
        }
    }
}

/** How much is left, as a block of the Accent that empties from the top. */
@Composable
fun EmptyingBlock(share: () -> Float, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val tokens = Brise.tokens
    val full = tokens.colorAccentFill
    val emptied = full.copy(alpha = EMPTIED).compositeOver(tokens.colorNeutralBlack)
    CompositionLocalProvider(LocalContentColor provides tokens.colorTextOnAccent) {
        Box(
            modifier.clip(tokens.shapeSurface).drawBehind {
                drawRect(emptied)
                val height = size.height * share().coerceIn(0f, 1f)
                drawRect(full, Offset(0f, size.height - height), Size(size.width, height))
            },
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/** What takes over the phone: the whole screen in the Accent, with a title, one line, and at most two answers. */
@Composable
fun TakeOver(title: String, line: String, modifier: Modifier = Modifier, top: Dp = Brise.tokens.space8, bottom: Dp = Brise.tokens.space6, middle: @Composable () -> Unit = {}, answers: @Composable RowScope.() -> Unit) {
    val tokens = Brise.tokens
    CompositionLocalProvider(LocalContentColor provides tokens.colorTextOnAccent) {
        Column(modifier.fillMaxSize().background(tokens.colorAccentFill).padding(start = tokens.space5, top = top, end = tokens.space5, bottom = bottom), Arrangement.spacedBy(tokens.space6)) {
            Text(title, style = tokens.typeTitle)
            Text(line, style = tokens.typeNumber, maxLines = 1)
            Column(Modifier.weight(1f), Arrangement.Bottom) { middle() }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(tokens.tileGap), content = answers)
        }
    }
}

/** An answer to a [TakeOver]. The [plain] one is the quieter of the two. */
@Composable
fun RowScope.Answer(text: String, onClick: () -> Unit, plain: Boolean = false) {
    val tokens = Brise.tokens
    val fill = if (plain) tokens.fillQuietOnAccent else tokens.colorTextOnAccent
    Box(
        Modifier.weight(1f).pressable(onClick).background(fill, tokens.shapeControl).heightIn(min = tokens.sizeTouchTarget + tokens.space3).padding(horizontal = tokens.space3),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = tokens.typeBodyStrong, color = if (plain) tokens.colorTextOnAccent else tokens.colorAccentFill, maxLines = 1)
    }
}
