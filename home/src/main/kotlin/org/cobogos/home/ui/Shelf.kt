package org.cobogos.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.Field
import org.cobogos.brise.ListItem
import org.cobogos.brise.Overline
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pageTop
import org.cobogos.brise.statusTop
import org.cobogos.home.R
import org.cobogos.home.apps.App
import org.cobogos.home.apps.Person
import org.cobogos.home.apps.SearchResults
import org.cobogos.home.apps.SettingEntry

/** One search over apps, people, and settings, and the web after them. Before anything is typed it shows the recent apps. */
@Composable
fun Shelf(
    query: TextFieldState,
    results: SearchResults,
    recent: List<App>,
    onOpenApp: (App) -> Unit,
    onOpenPerson: (Person) -> Unit,
    onOpenSetting: (SettingEntry) -> Unit,
    onSearchWeb: (String) -> Unit,
    modifier: Modifier = Modifier,
    focus: FocusRequester = FocusRequester(),
) {
    val tokens = Brise.tokens

    @Composable
    fun Group(title: Int, any: Boolean, content: @Composable () -> Unit) {
        if (!any) return
        Overline(stringResource(title), Modifier.padding(top = tokens.space3).semantics { heading() }, tokens.colorTextSecondary)
        content()
    }
    Column(
        modifier
            .fillMaxSize()
            .padding(top = statusTop(), bottom = pageBottom())
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = tokens.space5, top = pageTop() - statusTop(), end = tokens.space5, bottom = tokens.space6),
        Arrangement.spacedBy(tokens.space3),
    ) {
        Overline(stringResource(R.string.search))
        Field(query, stringResource(R.string.search_hint), Modifier.focusRequester(focus), KeyboardOptions(imeAction = ImeAction.Go)) {
            // Enter opens the first result. The web is the last one, and is always there.
            val app = results.apps.firstOrNull()
            val person = results.people.firstOrNull()
            val setting = results.settings.firstOrNull()
            when {
                app != null -> onOpenApp(app)
                person != null -> onOpenPerson(person)
                setting != null -> onOpenSetting(setting)
                query.text.isNotBlank() -> onSearchWeb(query.text.toString())
            }
        }
        if (query.text.isBlank()) {
            Group(R.string.recent, recent.isNotEmpty()) { recent.forEach { AppRow(it, { onOpenApp(it) }) } }
        } else {
            Group(R.string.apps, results.apps.isNotEmpty()) { results.apps.forEach { AppRow(it, { onOpenApp(it) }) } }
            Group(R.string.people, results.people.isNotEmpty()) {
                results.people.forEach { ListItem(it.name, detail = stringResource(R.string.contact), icon = BriseIcons.Contact) { onOpenPerson(it) } }
            }
            Group(R.string.settings, results.settings.isNotEmpty()) {
                results.settings.forEach { ListItem(it.name, detail = stringResource(R.string.setting), icon = BriseIcons.Gear) { onOpenSetting(it) } }
            }
            Group(R.string.web, true) { ListItem(query.text.toString().trim(), detail = stringResource(R.string.search_google), icon = BriseIcons.Browser) { onSearchWeb(query.text.toString()) } }
        }
    }
}
