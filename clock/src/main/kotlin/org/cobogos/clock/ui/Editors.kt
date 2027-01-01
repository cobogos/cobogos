package org.cobogos.clock.ui

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import android.text.format.DateFormat
import java.text.Normalizer
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.Command
import org.cobogos.brise.Field
import org.cobogos.brise.ListItem
import org.cobogos.brise.Several
import org.cobogos.brise.Text
import org.cobogos.brise.Wheel
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pageTop
import org.cobogos.brise.statusTop
import org.cobogos.clock.Alarm
import org.cobogos.clock.R

/** A page that sets one thing: its name, what it holds, and the command that keeps it. */
@Composable
private fun Editor(title: String, commands: List<Command>, content: @Composable ColumnScope.() -> Unit) {
    val tokens = Brise.tokens
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).padding(top = statusTop()).verticalScroll(rememberScrollState()).padding(start = tokens.space5, top = pageTop() - statusTop(), end = tokens.space5, bottom = tokens.space6), Arrangement.spacedBy(tokens.space6)) {
            Text(title, Modifier.semantics { heading() }, tokens.typeDisplay, maxLines = 1)
            content()
        }
        Foot(commands)
    }
}

private fun numbers(range: IntRange): List<String> = range.map { "%02d".format(it) }

@Composable
internal fun AlarmEditor(alarm: Alarm, known: Boolean, onSave: (Alarm) -> Unit, onDelete: () -> Unit) {
    val tokens = Brise.tokens
    val context = LocalContext.current
    val whole = DateFormat.is24HourFormat(context)
    var hour by remember { mutableIntStateOf(alarm.hour) }
    var minute by remember { mutableIntStateOf(alarm.minute) }
    var days by remember { mutableStateOf(alarm.days) }
    var sound by remember { mutableStateOf(alarm.sound) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        @Suppress("DEPRECATION") val picked = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        // The one of the phone is kept as such, so that the alarm follows it when it changes.
        sound = if (picked == RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)) null else picked?.toString().orEmpty()
    }
    val save = Command(BriseIcons.Check, stringResource(R.string.save)) { onSave(alarm.copy(hour = hour, minute = minute, days = days, sound = sound, on = true, snoozedUntil = null)) }
    val delete = Command(BriseIcons.Trash, stringResource(R.string.delete), onDelete)
    Editor(stringResource(R.string.alarm_title), if (known) listOf(save, delete) else listOf(save)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(tokens.space2, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            if (whole) {
                Wheel(numbers(0..23), hour, { hour = it }, stringResource(R.string.hour))
            } else {
                // Twelve comes before one, as on a clock.
                Wheel(listOf("12") + (1..11).map { "$it" }, hour % 12, { hour = it + hour / 12 * 12 }, stringResource(R.string.hour))
            }
            Text(":", style = tokens.typeDisplay)
            Wheel(numbers(0..59), minute, { minute = it }, stringResource(R.string.minute))
            if (!whole) Wheel(listOf(context.halfOfDay(false), context.halfOfDay(true)), hour / 12, { hour = hour % 12 + it * 12 }, stringResource(R.string.half_of_day))
        }
        Column(verticalArrangement = Arrangement.spacedBy(tokens.space2)) {
            Text(stringResource(R.string.repeat), style = tokens.typeTitle)
            Text(context.spell(days), style = tokens.typeCaption, color = tokens.colorTextSecondary)
            Several(context.week().map { Triple(it, context.letter(it), context.name(it)) }, days, { days = it })
        }
        ListItem(stringResource(R.string.sound), detail = soundName(sound)) {
            picker.launch(
                Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, if (sound == null) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) else sound?.ifEmpty { null }?.let(Uri::parse)),
            )
        }
    }
}

@Composable
private fun soundName(sound: String?): String {
    val context = LocalContext.current
    return when (sound) {
        null -> stringResource(R.string.sound_of_the_phone)
        "" -> stringResource(R.string.no_sound)
        else -> remember(sound) { runCatching { RingtoneManager.getRingtone(context, Uri.parse(sound))?.getTitle(context) }.getOrNull().orEmpty() }
    }
}

/** Any length for the timer, in hours, minutes, and seconds. */
@Composable
internal fun LengthPicker(onStart: (Long) -> Unit) {
    val tokens = Brise.tokens
    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(5) }
    var seconds by remember { mutableIntStateOf(0) }
    val length = ((hours * 60L + minutes) * 60 + seconds) * 1000
    @Composable fun Part(range: IntRange, value: Int, name: Int, onChoose: (Int) -> Unit) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Wheel(numbers(range), value, onChoose, stringResource(name))
        Text(stringResource(name), style = tokens.typeCaption, color = tokens.colorTextSecondary)
    }
    Editor(stringResource(R.string.timer_title), if (length == 0L) emptyList() else listOf(Command(BriseIcons.Check, stringResource(R.string.start)) { onStart(length) })) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
            Part(0..23, hours, R.string.hours) { hours = it }
            Part(0..59, minutes, R.string.minutes) { minutes = it }
            Part(0..59, seconds, R.string.seconds) { seconds = it }
        }
    }
}

/** Lower case, and without accents, so that "sao" finds São Paulo. */
private fun plain(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD).filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }.lowercase()

@Composable
internal fun CityPicker(chosen: List<String>, onCity: (String) -> Unit) {
    val tokens = Brise.tokens
    val context = LocalContext.current
    val all = remember { context.everyCity().filter { it.zone !in chosen } }
    val search = rememberTextFieldState()
    val wanted = plain(search.text.toString().trim())
    val found = remember(wanted) { all.filter { city -> plain(city.name).split(' ', '-').any { it.startsWith(wanted) } || plain(city.name).startsWith(wanted) } }
    Column(Modifier.fillMaxSize().padding(start = tokens.space5, top = pageTop(), end = tokens.space5).imePadding(), Arrangement.spacedBy(tokens.space5)) {
        Text(stringResource(R.string.city_title), Modifier.semantics { heading() }, tokens.typeDisplay, maxLines = 1)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = tokens.space4), verticalArrangement = Arrangement.spacedBy(tokens.space2)) {
            items(found, { it.zone }) { city -> ListItem(city.name) { onCity(city.zone) } }
        }
        // What is touched is at the bottom, and the keyboard opens under it.
        Field(search, stringResource(R.string.search_city), Modifier.padding(bottom = pageBottom() + tokens.space3), onEnter = { found.firstOrNull()?.let { onCity(it.zone) } })
    }
}
