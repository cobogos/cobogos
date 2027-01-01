package org.cobogos.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.launch
import org.cobogos.brise.Brise
import org.cobogos.brise.ICON_WEIGHT
import org.cobogos.brise.MotionLevel
import org.cobogos.brise.Text
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pageTop
import org.cobogos.brise.pressable
import org.cobogos.brise.shapeControl
import org.cobogos.brise.statusTop
import org.cobogos.home.R
import org.cobogos.home.apps.ALPHABET
import org.cobogos.home.apps.App
import org.cobogos.home.apps.Letter
import org.cobogos.home.apps.OTHER_LETTER
import org.cobogos.home.grid.TileId

/** An app by its symbol, with no box, and its name. */
@Composable
fun AppRow(app: App, onOpen: () -> Unit, modifier: Modifier = Modifier, held: Boolean = false, onHold: (() -> Unit)? = null) {
    val tokens = Brise.tokens
    val outline = if (held) Modifier.border(tokens.borderWidth, tokens.colorTextPrimary, tokens.shapeControl) else Modifier
    Row(
        modifier
            .fillMaxWidth()
            .semantics { selected = held }
            .pressable(onOpen, onHoldLabel = stringResource(R.string.arrange), onHold = onHold)
            .then(outline)
            .heightIn(min = tokens.sizeTouchTarget),
        Arrangement.spacedBy(tokens.space4),
        Alignment.CenterVertically,
    ) {
        AppSymbolView(app, tokens.sizeIcon, weight = ICON_WEIGHT)
        Text(app.name, style = tokens.typeTitle, maxLines = 1)
    }
}

/** Where each letter's heading is in the list, whose first item is the title. */
internal fun headingPositions(letters: List<Letter>): Map<Char, Int> {
    var at = 1
    return letters.associate { letter -> (letter.letter to at).also { at += 1 + letter.apps.size } }
}

@Composable
fun AppList(letters: List<Letter>, held: TileId?, onOpen: (App) -> Unit, onHold: (App?) -> Unit, modifier: Modifier = Modifier, bottom: Dp = pageBottom(), list: LazyListState = rememberLazyListState()) {
    val tokens = Brise.tokens
    val scope = rememberCoroutineScope()
    val positions = remember(letters) { headingPositions(letters) }
    val height by remember(list) { derivedStateOf { list.layoutInfo.viewportSize.height } }
    val before = remember { mutableIntStateOf(0) }
    // Holding an app brings the Command Bar, and the list gets shorter: the app must not end up under it.
    LaunchedEffect(held, height) {
        val lost = before.intValue - height
        before.intValue = height
        if (held == null) return@LaunchedEffect
        val row = list.layoutInfo.visibleItemsInfo.find { it.key == held.toString() }
        val hidden = if (row != null) row.offset + row.size - list.layoutInfo.viewportEndOffset else lost
        if (hidden <= 0) return@LaunchedEffect
        if (tokens.motion == MotionLevel.Reduced) list.scrollBy(hidden.toFloat()) else list.animateScrollBy(hidden.toFloat())
    }
    Row(modifier.fillMaxSize().padding(top = statusTop(), bottom = bottom)) {
        LazyColumn(
            Modifier.weight(1f).fillMaxHeight(),
            list,
            PaddingValues(start = tokens.space5, top = pageTop() - statusTop(), end = tokens.space2, bottom = tokens.space6),
            verticalArrangement = Arrangement.spacedBy(tokens.space1),
        ) {
            item(key = "title") { Text(stringResource(R.string.apps_title), Modifier.semantics { heading() }, tokens.typeDisplay, maxLines = 1) }
            letters.forEach { letter ->
                item(key = letter.letter) {
                    Text(letter.letter.toString(), Modifier.padding(top = tokens.space4).semantics { heading() }, tokens.typePivot, tokens.colorAccentText)
                }
                items(letter.apps, key = { it.id.toString() }) { app ->
                    AppRow(app, { if (held != null) onHold(app) else onOpen(app) }, held = held == app.id, onHold = { onHold(app) })
                }
            }
        }
        Alphabet(positions.keys, bottom) { letter ->
            val to = positions[letter] ?: return@Alphabet
            scope.launch { if (tokens.motion == MotionLevel.Reduced) list.scrollToItem(to) else list.animateScrollToItem(to) }
        }
    }
}

/** The alphabet at the side: a tap, or a finger sliding along it, jumps to a letter. */
@Composable
private fun Alphabet(present: Set<Char>, bottom: Dp, onLetter: (Char) -> Unit) {
    val tokens = Brise.tokens
    val shown = remember(present) { (if (OTHER_LETTER in present) listOf(OTHER_LETTER) else emptyList()) + ALPHABET.toList() }
    Column(
        Modifier
            .fillMaxHeight()
            .width(tokens.space8)
            // A screen reader has the headings of the list for this.
            .clearAndSetSemantics { }
            .pointerInput(shown, present) {
                var last: Char? = null
                fun at(y: Float) {
                    val letter = shown[(y / size.height * shown.size).toInt().coerceIn(shown.indices)]
                    if (letter != last && letter in present) onLetter(letter)
                    last = letter
                }
                awaitEachGesture {
                    last = null
                    val down = awaitFirstDown()
                    down.consume()
                    at(down.position.y)
                    drag(down.id) { at(it.position.y); it.consume() }
                }
            }
            .padding(top = pageTop() - statusTop(), bottom = tokens.space4),
        Arrangement.SpaceBetween,
        Alignment.CenterHorizontally,
    ) {
        shown.forEach { letter ->
            val here = letter in present
            Text(letter.toString(), Modifier.weight(1f, fill = false).alpha(if (here) 1f else tokens.tileReceded), tokens.typeOverline.copy(letterSpacing = tokens.typeBody.letterSpacing, fontWeight = tokens.typeBody.fontWeight), if (here) tokens.colorAccentText else tokens.colorTextSecondary)
        }
    }
}
