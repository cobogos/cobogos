package org.cobogos.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import org.cobogos.brise.Brise
import org.cobogos.brise.Choice
import org.cobogos.brise.Field
import org.cobogos.brise.FittedText
import org.cobogos.brise.ListItem
import org.cobogos.brise.Pivot
import org.cobogos.brise.PivotSection
import org.cobogos.brise.Slider
import org.cobogos.brise.SwitchItem
import org.cobogos.brise.Text
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pageTop

/** How long the size of the text rests before the whole phone takes it. */
private const val SETTLE = 400L

/** The categories with their search, and the category that is open. */
@Composable
fun SettingsScreen(onOpen: (Screen) -> Unit, values: Values, first: Category? = null, at: Int = 0) {
    var open by rememberSaveable { mutableStateOf(first) }
    var section by rememberSaveable { mutableStateOf(at) }
    // Kept here, so that going back finds the list as it was left.
    val query = rememberTextFieldState()
    val scroll = rememberScrollState()
    BackHandler(open != null) { open = null }
    BackHandler(open == null && query.text.isNotEmpty()) { query.edit { replace(0, length, "") } }

    Box(Modifier.fillMaxSize().background(Brise.tokens.colorBackground)) {
        when (val category = open) {
            null -> Root(query, scroll) { section = it.section ?: 0; open = it.category }
            else -> key(category) { CategoryScreen(category, section, values, onOpen) }
        }
    }
}

@Composable
private fun Root(query: TextFieldState, scroll: ScrollState, onFound: (Found) -> Unit) {
    val tokens = Brise.tokens
    val context = LocalContext.current
    val index = remember(context, LocalConfiguration.current) { Index(context::getString) }
    val found = remember(index, query.text.toString()) { index.find(query.text.toString()) }
    Column(Modifier.fillMaxSize().padding(start = tokens.space5, top = pageTop(), end = tokens.space5).imePadding(), Arrangement.spacedBy(tokens.space5)) {
        FittedText(stringResource(R.string.settings_title), Modifier.semantics { heading() })
        Field(query, stringResource(R.string.search)) { found.firstOrNull()?.let(onFound) }
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(bottom = pageBottom() + tokens.space6), Arrangement.spacedBy(tokens.space3)) {
            found.forEach { one -> ListItem(one.name, detail = one.detail, icon = one.category.icon.takeIf { one.section == null }) { onFound(one) } }
            if (found.isEmpty()) Text(stringResource(R.string.nothing), color = tokens.colorTextSecondary)
        }
    }
}

@Composable
private fun CategoryScreen(category: Category, section: Int, values: Values, onOpen: (Screen) -> Unit) {
    Pivot(
        stringResource(category.title).lowercase(),
        modifier = Modifier.padding(top = pageTop()),
        above = stringResource(R.string.app_name),
        state = rememberPagerState(section) { category.sections.size },
        sections = category.sections.map { one ->
            PivotSection(one.icon, stringResource(one.name)) {
                one.entries.forEach { entry ->
                    when (entry) {
                        is Opens -> ListItem(stringResource(entry.name), detail = entry.detail?.let { stringResource(it) }) { onOpen(entry.screen) }
                        is Control -> if (values.has(entry.key)) ControlOf(entry, values)
                    }
                }
            }
        },
    )
}

@Composable
private fun ControlOf(control: Control, values: Values) {
    val tokens = Brise.tokens
    val name = stringResource(control.name)
    val value = values[control.key]
    when (control) {
        is Switch -> SwitchItem(name, value == control.on, { values[control.key] = if (it) control.on else control.off }, detail = control.detail?.let { stringResource(it) })
        is Pick -> Column(verticalArrangement = Arrangement.spacedBy(tokens.space2)) {
            Text(name, style = tokens.typeTitle)
            Choice(control.options.map { (one, label) -> one to stringResource(label) }, value, { values[control.key] = it })
        }
        is Slide -> Column(verticalArrangement = Arrangement.spacedBy(tokens.space2)) {
            Text(name, style = tokens.typeTitle)
            if (control.sample == null) {
                Slider(control.scale.share(value), { values[control.key] = control.scale.value(it) }, name)
            } else {
                Sized(control, value, name) { values[control.key] = it }
            }
        }
    }
}

/** A slider that changes every text of the phone, and so its own place. The sample follows the finger, and the phone follows once it rests. */
@Composable
private fun Sized(control: Slide, value: String, name: String, onChange: (String) -> Unit) {
    val tokens = Brise.tokens
    var chosen by remember(value) { mutableStateOf(value) }
    LaunchedEffect(chosen) { if (chosen != value) { delay(SETTLE); onChange(chosen) } }
    Slider(control.scale.share(chosen), { chosen = control.scale.value(it) }, name)
    val grown = (chosen.toFloatOrNull() ?: 1f) / (value.toFloatOrNull() ?: 1f)
    Text(stringResource(control.sample!!), style = tokens.typeBody.copy(fontSize = tokens.typeBody.fontSize * grown))
}
