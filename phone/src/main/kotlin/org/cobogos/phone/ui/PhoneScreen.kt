package org.cobogos.phone.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.Button
import org.cobogos.brise.FittedText
import org.cobogos.brise.Icon
import org.cobogos.brise.IconButton
import org.cobogos.brise.ListItem
import org.cobogos.brise.Overline
import org.cobogos.brise.Pivot
import org.cobogos.brise.PivotSection
import org.cobogos.brise.Text
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pageTop
import org.cobogos.brise.pressable
import org.cobogos.brise.shapeSurface
import org.cobogos.phone.Kind
import org.cobogos.phone.Numbers
import org.cobogos.phone.Person
import org.cobogos.phone.R
import org.cobogos.phone.Recent
import org.cobogos.phone.byDay
import org.cobogos.phone.byNumber
import org.cobogos.phone.canBeSaved
import org.cobogos.phone.matching

/** The sections, in order. */
const val RECENT = 0
const val KEYPAD = 1
const val PEOPLE = 2

/** How many favorites are side by side. */
private const val ACROSS = 4

/** What the app knows. Null is not read yet, and says nothing. */
data class Known(val people: List<Person>? = null, val recent: List<Recent>? = null, val isPhoneApp: Boolean = true)

/** What the screens ask of the phone. */
interface Asks {
    fun call(number: String)
    fun voicemail()
    fun message(number: String)
    /** Makes a new contact with this number. */
    fun save(number: String)
    /** The sound of a key. */
    fun key(key: Char)
    /** A number as it is written in this country. */
    fun spell(number: String): String
    fun becomePhoneApp()
}

@Composable
fun PhoneScreen(known: Known, asks: Asks, pages: PagerState = rememberPagerState { 3 }, dialed: String, onDialed: (String) -> Unit, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()) {
    val tokens = Brise.tokens
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val person = open?.let { key -> known.people?.find { it.key == key } }
    // Someone without a contact is opened by the number. Once it is saved, the same page is of the person.
    var number by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(person != null || number != null) { open = null; number = null }
    val numbers = remember(known.people) { known.people.orEmpty().byNumber() }
    val days = remember(known.recent, zone) { known.recent?.byDay(zone) }
    val last = remember(known.recent) { known.recent?.filter { it.kind == Kind.Outgoing }?.maxByOrNull { it.at }?.number }
    val onPerson = { one: Person -> open = one.key }

    Box(Modifier.fillMaxSize().background(tokens.colorBackground).padding(bottom = pageBottom())) {
        val shown = person ?: number?.let(numbers::of)
        if (shown != null || number != null) {
            PersonPage(shown, number.orEmpty(), asks)
        } else if (!known.isPhoneApp) {
            Column(Modifier.padding(start = tokens.space5, top = pageTop(), end = tokens.space5), Arrangement.spacedBy(tokens.space5)) {
                FittedText(stringResource(R.string.phone_title), Modifier.semantics { heading() })
                Text(stringResource(R.string.become_detail))
                Button(stringResource(R.string.become), asks::becomePhoneApp)
            }
        } else {
            Pivot(
                stringResource(R.string.phone_title),
                modifier = Modifier.padding(top = pageTop()),
                state = pages,
                sections = listOf(
                    PivotSection.list(BriseIcons.Clock, stringResource(R.string.recent)) { recent(days, numbers, today, zone, asks, onPerson) { number = it } },
                    PivotSection(BriseIcons.Keypad, stringResource(R.string.keypad)) { Dialer(dialed, onDialed, known.people.orEmpty(), last, asks) },
                    PivotSection.list(BriseIcons.Contact, stringResource(R.string.people)) { people(known.people, asks, onPerson) },
                ),
            )
        }
    }
}

private fun LazyListScope.recent(days: List<Pair<LocalDate, List<Recent>>>?, numbers: Numbers, today: LocalDate, zone: ZoneId, asks: Asks, onPerson: (Person) -> Unit, onNumber: (String) -> Unit) {
    if (days == null) return
    if (days.isEmpty()) item { Text(stringResource(R.string.no_calls), color = Brise.tokens.colorTextSecondary) }
    days.forEachIndexed { index, (day, calls) ->
        item("day $day", "day") { Heading(LocalContext.current.spell(day, today), first = index == 0) }
        items(calls, { it.ids.first() }, { "call" }) { call ->
            val person = numbers.of(call.number)
            val name = person?.name ?: call.name ?: if (call.number.isEmpty()) stringResource(R.string.hidden_number) else asks.spell(call.number)
            val line = stringResource(call.kind.words(), LocalContext.current.spell(call.at, zone)) + if (call.ids.size > 1) " (${call.ids.size})" else ""
            val onOpen = when {
                person != null -> ({ onPerson(person) })
                call.number.isNotEmpty() -> ({ onNumber(call.number) })
                else -> null
            }
            CallRow(name, line, call.kind == Kind.Missed, onOpen, if (call.number.isEmpty()) null else ({ asks.call(call.number) }))
        }
    }
}

private fun LazyListScope.people(people: List<Person>?, asks: Asks, onPerson: (Person) -> Unit) {
    if (people == null) return
    if (people.isEmpty()) item { Text(stringResource(R.string.no_people), color = Brise.tokens.colorTextSecondary) }
    val favorites = people.filter { it.favorite }.chunked(ACROSS)
    items(favorites, { "tiles ${it.first().key}" }, { "tiles" }) { Favorites(it, onPerson) }
    if (favorites.isNotEmpty()) item(contentType = "gap") { Spacer(Modifier.padding(top = Brise.tokens.space4)) }
    items(people, { it.key }, { "person" }) { person -> CallRow(person.name, null, false, { onPerson(person) }) { asks.call(person.numbers.first()) } }
}

@Composable
private fun Heading(text: String, first: Boolean) {
    val tokens = Brise.tokens
    Overline(text, Modifier.padding(top = if (first) tokens.space2 else tokens.space5, bottom = tokens.space2), tokens.colorTextSecondary)
}

/** The favorites as Small Tiles. */
@Composable
private fun Favorites(people: List<Person>, onPerson: (Person) -> Unit) {
    val tokens = Brise.tokens
    Row(Modifier.padding(bottom = tokens.tileGap), Arrangement.spacedBy(tokens.tileGap)) {
        people.forEach { person ->
            Column(
                Modifier
                    .weight(1f)
                    .pressable({ onPerson(person) }, tile = true)
                    .background(tokens.colorAccentFill, tokens.shapeSurface)
                    .aspectRatio(1f)
                    .padding(tokens.space2),
                Arrangement.SpaceBetween,
            ) {
                Text(person.name.take(1), style = tokens.typePivot, color = tokens.colorTextOnAccent, maxLines = 1)
                Text(person.name, style = tokens.typeCaption, color = tokens.colorTextOnAccent, maxLines = 1)
            }
        }
        repeat(ACROSS - people.size) { Spacer(Modifier.weight(1f)) }
    }
}

/** Touching the name opens the person. Calling is always its own button, so that nobody is called by accident. */
@Composable
private fun CallRow(name: String, line: String?, missed: Boolean, onOpen: (() -> Unit)?, onCall: (() -> Unit)?) {
    val tokens = Brise.tokens
    Row(Modifier.fillMaxWidth().heightIn(min = tokens.sizeTouchTarget + tokens.space3), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).then(if (onOpen == null) Modifier else Modifier.pressable(onOpen))) {
            Text(name, style = tokens.typeTitle, maxLines = 1)
            if (line != null) Text(line, style = tokens.typeCaption, color = if (missed) tokens.colorError else tokens.colorTextSecondary, maxLines = 1)
        }
        if (onCall != null) IconButton(BriseIcons.Phone, stringResource(R.string.call_person, name), onCall)
    }
}

/** What is offered under the number: the person it matches, or to save it. */
@Composable
private fun Offer(text: String, onClick: () -> Unit) {
    val tokens = Brise.tokens
    Box(Modifier.pressable(onClick).heightIn(min = tokens.sizeTouchTarget).padding(horizontal = tokens.space4), Alignment.Center) {
        Text(text, color = tokens.colorAccentText, maxLines = 1)
    }
}

/** With nothing written, Call writes the [last] number that was called. */
@Composable
private fun Dialer(dialed: String, onDialed: (String) -> Unit, people: List<Person>, last: String?, asks: Asks) {
    val tokens = Brise.tokens
    val match = remember(people, dialed) { people.matching(dialed) }
    Column(verticalArrangement = Arrangement.spacedBy(tokens.space3)) {
        Column(Modifier.fillMaxWidth().heightIn(min = tokens.sizeTouchTarget * 2), Arrangement.Bottom, Alignment.CenterHorizontally) {
            FittedText(asks.spell(dialed))
            if (match != null) {
                Offer(match.first.name) { onDialed(match.second.filter { it.isDigit() || it == '+' }) }
            } else if (dialed.canBeSaved()) {
                Offer(stringResource(R.string.save_contact)) { asks.save(dialed) }
            }
        }
        Keypad({ asks.key(it); onDialed(dialed + it) }) { if (it == '0') onDialed("$dialed+") else asks.voicemail() }
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.tileGap)) {
            Button(stringResource(R.string.call), { if (dialed.isNotEmpty()) asks.call(dialed) else if (last != null) onDialed(last) }, Modifier.weight(1f))
            if (dialed.isNotEmpty()) {
                Box(Modifier.pressable({ onDialed(dialed.dropLast(1)) }, onHoldLabel = stringResource(R.string.erase_all), onHold = { onDialed("") }).size(tokens.sizeTouchTarget), Alignment.Center) {
                    Icon(BriseIcons.Erase, label = stringResource(R.string.erase))
                }
            }
        }
    }
}

/** A person, or a [number] that is nobody's yet, which can be saved. */
@Composable
private fun PersonPage(person: Person?, number: String, asks: Asks) {
    val tokens = Brise.tokens
    LazyColumn(Modifier.fillMaxSize().padding(start = tokens.space5, top = pageTop(), end = tokens.space5), verticalArrangement = Arrangement.spacedBy(tokens.space4)) {
        item { FittedText(person?.name ?: asks.spell(number), Modifier.semantics { heading() }.padding(bottom = tokens.space2)) }
        items(person?.numbers ?: listOf(number)) { number ->
            Column(verticalArrangement = Arrangement.spacedBy(tokens.space4)) {
                ListItem(stringResource(R.string.call), detail = asks.spell(number), icon = BriseIcons.Phone) { asks.call(number) }
                ListItem(stringResource(R.string.message), detail = asks.spell(number), icon = BriseIcons.Message) { asks.message(number) }
                if (person == null) ListItem(stringResource(R.string.save_contact), icon = BriseIcons.Addperson) { asks.save(number) }
            }
        }
    }
}

private fun Kind.words() = when (this) {
    Kind.Incoming -> R.string.kind_incoming
    Kind.Outgoing -> R.string.kind_outgoing
    Kind.Missed -> R.string.kind_missed
    Kind.Declined -> R.string.kind_declined
}

private fun Context.spell(at: Instant, zone: ZoneId): String {
    val pattern = DateFormat.getBestDateTimePattern(resources.configuration.locales[0], if (DateFormat.is24HourFormat(this)) "Hm" else "hm")
    return at.atZone(zone).format(DateTimeFormatter.ofPattern(pattern, resources.configuration.locales[0]))
}

/** Today and yesterday by their names, the last days by the day of the week, and the others by their date. */
private fun Context.spell(day: LocalDate, today: LocalDate): String {
    val locale = resources.configuration.locales[0]
    return when (val ago = today.toEpochDay() - day.toEpochDay()) {
        0L -> getString(R.string.today)
        1L -> getString(R.string.yesterday)
        else -> day.format(DateTimeFormatter.ofPattern(if (ago in 2..6) "EEEE" else DateFormat.getBestDateTimePattern(locale, if (day.year == today.year) "dMMMM" else "dMMMMy"), locale))
    }
}
