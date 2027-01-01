package org.cobogos.phone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.Command
import org.cobogos.brise.CommandBar
import org.cobogos.brise.Field
import org.cobogos.brise.FittedText
import org.cobogos.brise.ListItem
import org.cobogos.brise.Overline
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pageTop
import org.cobogos.phone.Draft
import org.cobogos.phone.Person
import org.cobogos.phone.R
import org.cobogos.phone.draft

/** A page with its commands under it. Their color goes on behind the navigation bar. */
@Composable
internal fun Page(commands: List<Command>, content: @Composable () -> Unit) = Column(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f)) { content() }
    if (commands.isEmpty()) Spacer(Modifier.height(pageBottom()))
    else Box(Modifier.background(Brise.tokens.colorSurface).padding(bottom = pageBottom())) { CommandBar(commands) }
}

/** A person, or a [number] that is nobody's yet, which can be saved. */
@Composable
internal fun PersonPage(person: Person?, number: String, asks: Asks, onEdit: () -> Unit) {
    val tokens = Brise.tokens
    val commands = if (person == null) listOf(Command(BriseIcons.Addperson, stringResource(R.string.save_contact), onEdit)) else listOf(
        Command(BriseIcons.Edit, stringResource(R.string.edit), onEdit),
        Command(if (person.favorite) BriseIcons.Staroff else BriseIcons.Star, stringResource(if (person.favorite) R.string.not_favorite else R.string.favorite)) { asks.favorite(person, !person.favorite) },
    )
    Page(commands) {
        LazyColumn(Modifier.fillMaxSize().padding(start = tokens.space5, top = pageTop(), end = tokens.space5), verticalArrangement = Arrangement.spacedBy(tokens.space4)) {
            item { FittedText(person?.name ?: asks.spell(number), Modifier.semantics { heading() }.padding(bottom = tokens.space2)) }
            items(person?.numbers ?: listOf(number)) { number ->
                Column(verticalArrangement = Arrangement.spacedBy(tokens.space4)) {
                    ListItem(stringResource(R.string.call), detail = asks.spell(number), icon = BriseIcons.Phone) { asks.call(number) }
                    ListItem(stringResource(R.string.message), detail = asks.spell(number), icon = BriseIcons.Message) { asks.message(number) }
                }
            }
        }
    }
}

/** Writes the name and the numbers of someone. There is always one more line for another number. */
@Composable
internal fun PersonEditor(person: Person?, number: String, onDelete: () -> Unit, onSave: (Draft) -> Unit) {
    val tokens = Brise.tokens
    val first = remember { person?.draft() ?: Draft("", listOf(number).filter(String::isNotEmpty)) }
    val name = rememberTextFieldState(first.name)
    val numbers = remember { mutableStateListOf<TextFieldState>().apply { first.numbers.mapTo(this, ::TextFieldState); add(TextFieldState()) } }
    val draft = Draft(name.text.toString(), numbers.map { it.text.toString() })
    val focus = remember { FocusRequester() }
    val keyboard = LocalFocusManager.current
    LaunchedEffect(Unit) { if (person == null) focus.requestFocus() }
    LaunchedEffect(Unit) { snapshotFlow { numbers.last().text.isNotEmpty() }.collect { if (it) numbers += TextFieldState() } }
    val save = Command(BriseIcons.Check, stringResource(R.string.save)) { onSave(draft) }
    val delete = Command(BriseIcons.Trash, stringResource(R.string.delete)) { keyboard.clearFocus(); onDelete() }

    Box(Modifier.consumeWindowInsets(WindowInsets.navigationBars).imePadding()) {
        Page(listOfNotNull(save.takeIf { draft.canBeKept }, delete.takeIf { person != null })) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = tokens.space5, top = pageTop(), end = tokens.space5, bottom = tokens.space5), Arrangement.spacedBy(tokens.space3)) {
                FittedText(stringResource(if (person == null) R.string.new_contact_title else R.string.edit_contact_title), Modifier.semantics { heading() }.padding(bottom = tokens.space2))
                // The fields say the same to a screen reader.
                Overline(stringResource(R.string.name), Modifier.clearAndSetSemantics {}, tokens.colorTextSecondary)
                Field(name, stringResource(R.string.name), Modifier.focusRequester(focus), KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Next))
                Overline(stringResource(R.string.number), Modifier.padding(top = tokens.space3).clearAndSetSemantics {}, tokens.colorTextSecondary)
                numbers.forEachIndexed { index, one ->
                    Field(one, stringResource(if (index == 0) R.string.number else R.string.another_number), keyboard = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next))
                }
            }
        }
    }
}
