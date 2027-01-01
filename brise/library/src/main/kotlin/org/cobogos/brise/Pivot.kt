package org.cobogos.brise

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.rememberLifecycleOwner
import kotlin.math.abs
import kotlin.math.floor
import kotlinx.coroutines.launch

/** The most sections a Pivot may have: all of them are in sight at once. */
const val PIVOT_LIMIT = 4

/** How finely a title is measured when it does not fit. It is a precision, not a size. */
private val FIT_STEP = 1.sp // rule: not a type size

/** A section. What may grow without end, such as people or calls, is given as [rows]: only the ones in sight are made. */
class PivotSection private constructor(val icon: BriseIcon, val label: String, internal val content: (@Composable ColumnScope.() -> Unit)?, internal val rows: (LazyListScope.() -> Unit)?) {
    constructor(icon: BriseIcon, label: String, content: @Composable ColumnScope.() -> Unit) : this(icon, label, content, null)

    companion object {
        fun list(icon: BriseIcon, label: String, rows: LazyListScope.() -> Unit) = PivotSection(icon, label, null, rows)
    }
}

/** How far a list went, for the head. Its first row is the room of the head, so past it the head is folded. */
private fun LazyListState.gone(): Float = if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat() else Float.MAX_VALUE

/** How far the head is folded with a page scrolled by [scroll], when it folds over [range]. */
internal fun foldedBy(scroll: Float, range: Float, motion: MotionLevel): Float {
    if (range <= 0f) return 0f
    val share = (scroll / range).coerceIn(0f, 1f)
    // With Reduced motion the title does not follow the finger: it is either large or small.
    return if (motion == MotionLevel.Reduced) floor(share) else share
}

/**
 * A screen whose sections all show under its title, switched by swiping sideways. As a section
 * scrolls, the title shrinks to the Pivot size and the line above it and the icons fade.
 */
@Composable
fun Pivot(title: String, sections: List<PivotSection>, modifier: Modifier = Modifier, above: String? = null, state: PagerState = rememberPagerState { sections.size }) {
    require(sections.size in 1..PIVOT_LIMIT) { "a Pivot has at most $PIVOT_LIMIT sections" }
    val tokens = Brise.tokens
    val scrolls = List(sections.size) { rememberScrollState() }
    val lists = List(sections.size) { rememberLazyListState() }
    val density = LocalDensity.current
    var headerHeight by remember { mutableFloatStateOf(0f) }
    var titleTop by remember { mutableFloatStateOf(0f) }
    var titleSize by remember { mutableStateOf(tokens.typeDisplay.fontSize) }

    val smallLine = with(density) { tokens.typePivot.fontSize.toPx() * tokens.typePivot.lineHeight.value }
    val smallSize = with(density) { tokens.typePivot.fontSize.toPx() }
    val hasTabs = sections.size > 1
    fun range(): Float = with(density) {
        val icons = if (hasTabs) tokens.sizeIcon.toPx() + tokens.space1.toPx() else 0f
        headerHeight + tokens.space5.toPx() - smallLine - tokens.space2.toPx() + icons
    }
    fun fold(): Float {
        fun of(page: Int): Float {
            val section = sections.getOrNull(page) ?: return 0f
            return foldedBy(if (section.rows == null) scrolls[page].value.toFloat() else lists[page].gone(), range(), tokens.motion)
        }
        // Between two sections, the title is between what each of them asks for.
        val at = state.currentPage + state.currentPageOffsetFraction
        val left = floor(at).toInt()
        val here = of(left)
        val between = at - left
        return if (between == 0f) here else here + (of(left + 1) - here) * between
    }

    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minHeight = 0)
        val head = subcompose("head") {
            Column(Modifier.padding(horizontal = tokens.space5), Arrangement.spacedBy(tokens.space5)) {
                Column(Modifier.onSizeChanged { headerHeight = it.height.toFloat() }) {
                    if (above != null) {
                        Overline(above, Modifier.onSizeChanged { titleTop = it.height.toFloat() }.graphicsLayer { alpha = (1 - fold() * 2).coerceIn(0f, 1f) })
                    }
                    BasicText(
                        title,
                        Modifier
                            .semantics { heading() }
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0f, 0f)
                                val folded = fold()
                                val scale = 1 - (1 - smallSize / titleSize.toPx()) * folded
                                scaleX = scale
                                scaleY = scale
                                translationY = -(titleTop - (smallLine - smallSize) / 2) * folded
                            },
                        style = tokens.typeDisplay.copy(color = LocalContentColor.current),
                        maxLines = 1,
                        softWrap = false,
                        // A title always fits: it steps down, never below the Pivot size.
                        autoSize = TextAutoSize.StepBased(tokens.typePivot.fontSize, tokens.typeDisplay.fontSize, FIT_STEP),
                        onTextLayout = { titleSize = it.layoutInput.style.fontSize },
                    )
                }
                if (hasTabs) Tabs(sections, state, Modifier.graphicsLayer { translationY = -range() * fold() }) { (1 - fold() * 2).coerceIn(0f, 1f) }
            }
        }.map { it.measure(loose) }
        val headHeight = head.maxOf { it.height }

        val pages = subcompose("pages") {
            HorizontalPager(
                state,
                Modifier.fillMaxSize().drawWithContent {
                    clipRect(top = headHeight - range() * fold()) { this@drawWithContent.drawContent() }
                },
                key = { it },
            ) { page ->
                // The pager keeps the sections beside this one ready. Until one shows, it is not started,
                // so what counts or listens there waits, as it does when the whole app is out of sight.
                val seen by remember(state, page) { derivedStateOf { abs(state.getOffsetDistanceInPages(page)) < 1f } }
                val owner = rememberLifecycleOwner(if (seen) Lifecycle.State.RESUMED else Lifecycle.State.CREATED)
                CompositionLocalProvider(LocalLifecycleOwner provides owner) { Page(sections[page], scrolls[page], lists[page], headHeight) }
            }
        }.map { it.measure(constraints) }

        layout(constraints.maxWidth, constraints.maxHeight) {
            pages.forEach { it.place(0, 0) }
            head.forEach { it.place(0, 0) }
        }
    }
}

@Composable
private fun Page(section: PivotSection, scroll: ScrollState, list: LazyListState, headHeight: Int) {
    val tokens = Brise.tokens
    val top = with(LocalDensity.current) { headHeight.toDp() } + tokens.space5
    section.rows?.let { rows ->
        LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(start = tokens.space5, end = tokens.space5, bottom = tokens.space6)) {
            item(contentType = "head") { Spacer(Modifier.height(top)) }
            rows()
        }
    }
    section.content?.let { content ->
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(start = tokens.space5, top = top, end = tokens.space5, bottom = tokens.space6),
            Arrangement.spacedBy(tokens.space5),
            content = content,
        )
    }
}

@Composable
private fun Tabs(sections: List<PivotSection>, state: PagerState, modifier: Modifier, iconAlpha: () -> Float) {
    val tokens = Brise.tokens
    val scope = rememberCoroutineScope()
    Row(modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(tokens.space1)) {
        sections.forEachIndexed { index, section ->
            val current = state.targetPage == index
            val color = if (current) tokens.colorTextPrimary else tokens.colorTextSecondary
            Column(
                Modifier
                    .weight(1f)
                    .semantics { selected = current }
                    .pressable({
                        scope.launch { if (tokens.motion == MotionLevel.Reduced) state.scrollToPage(index) else state.animateScrollToPage(index) }
                    }, role = Role.Tab)
                    .heightIn(min = tokens.sizeTouchTarget),
                Arrangement.spacedBy(tokens.space1, Alignment.Bottom),
                Alignment.CenterHorizontally,
            ) {
                Icon(section.icon, Modifier.graphicsLayer { alpha = iconAlpha() }, color = color)
                Text(section.label, style = tokens.typeCaption, color = color, maxLines = 1)
                Box(Modifier.fillMaxWidth().height(tokens.sizeSlider).background(if (current) tokens.colorAccentFill else Color.Transparent, tokens.shapeInner))
            }
        }
    }
}
