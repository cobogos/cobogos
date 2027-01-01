package org.cobogos.clock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.ZoneId
import kotlinx.coroutines.delay
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.Button
import org.cobogos.brise.Command
import org.cobogos.brise.CommandBar
import org.cobogos.brise.Dialog
import org.cobogos.brise.EmptyingBlock
import org.cobogos.brise.LocalContentColor
import org.cobogos.brise.Pivot
import org.cobogos.brise.PivotSection
import org.cobogos.brise.Scrim
import org.cobogos.brise.Switch
import org.cobogos.brise.Text
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pageTop
import org.cobogos.brise.pressable
import org.cobogos.brise.shapeSurface
import org.cobogos.brise.tabular
import org.cobogos.brise.typeNumber
import org.cobogos.clock.Alarm
import org.cobogos.clock.ClockModel
import org.cobogos.clock.ClockState
import org.cobogos.clock.R
import org.cobogos.clock.Sounding
import org.cobogos.clock.Stopwatch
import org.cobogos.clock.Time
import org.cobogos.clock.spellStopwatch
import org.cobogos.clock.spellTimer

/** The lengths of a timer that start with one tap, in minutes. */
private val LENGTHS = listOf(1, 3, 5, 10, 15, 20, 30, 45)

private const val MINUTE = 60_000L

/** The sections, in order. */
const val ALARMS = 0
const val WORLD = 1
const val TIMER = 2
const val STOPWATCH = 3

/** A page over the sections, which Back leaves. */
private sealed interface Over {
    data class Editing(val alarm: Alarm, val known: Boolean) : Over
    data object Cities : Over
    data object Length : Over
}

@Composable
fun ClockScreen(model: ClockModel, time: Time, pages: PagerState = rememberPagerState { 4 }, onSaved: () -> Unit = {}) {
    val tokens = Brise.tokens
    val state by model.state.collectAsState()
    var over by remember { mutableStateOf<Over?>(null) }
    var leaving by remember { mutableStateOf<City?>(null) }
    BackHandler(over != null || leaving != null) { if (leaving != null) leaving = null else over = null }

    Box(Modifier.fillMaxSize().background(tokens.colorBackground)) {
        when (val page = over) {
            is Over.Editing -> AlarmEditor(page.alarm, page.known, { model.save(it); over = null; onSaved() }, { model.delete(page.alarm.id); over = null })
            Over.Cities -> CityPicker(state.cities) { model.addCity(it); over = null }
            Over.Length -> LengthPicker { model.startTimer(it); over = null; onSaved() }
            null -> Column(Modifier.fillMaxSize()) {
                Pivot(
                    stringResource(R.string.clock_title),
                    modifier = Modifier.weight(1f).padding(top = pageTop()),
                    state = pages,
                    sections = listOf(
                        PivotSection(BriseIcons.Alarm, stringResource(R.string.alarm)) {
                            Alarms(state, time.zone(), { over = Over.Editing(it, known = true) }) { alarm, on -> model.turn(alarm.id, on); if (on) onSaved() }
                        },
                        PivotSection(BriseIcons.Browser, stringResource(R.string.world)) { World(state.cities, time) { leaving = it } },
                        PivotSection(BriseIcons.Hourglass, stringResource(R.string.timer)) { TimerPage(state, model, time, onSaved) },
                        PivotSection(BriseIcons.Timer, stringResource(R.string.stopwatch)) { StopwatchPage(state, model, time) },
                    ),
                )
                // A command bar belongs to its section, and leaves with it.
                val command = when (pages.targetPage) {
                    ALARMS -> Command(BriseIcons.Add, stringResource(R.string.new_alarm)) { over = Over.Editing(Alarm(state.freeId(), 7, 0), known = false) }
                    WORLD -> Command(BriseIcons.Add, stringResource(R.string.add_city)) { over = Over.Cities }
                    TIMER -> if (state.timer == null) Command(BriseIcons.Hourglass, stringResource(R.string.other_length)) { over = Over.Length } else null
                    else -> null
                }
                Foot(listOfNotNull(command))
            }
        }
        leaving?.let { city ->
            Scrim(Modifier.fillMaxSize()) {
                Dialog(
                    stringResource(R.string.remove_city, city.name), stringResource(R.string.remove_city_detail),
                    stringResource(R.string.remove), { model.removeCity(city.zone); leaving = null },
                    stringResource(R.string.cancel), { leaving = null },
                )
            }
        }
    }
}

/** The command bar, whose color goes on behind the navigation bar. */
@Composable
internal fun Foot(commands: List<Command>) {
    if (commands.isEmpty()) return
    Column(Modifier.background(Brise.tokens.colorSurface).padding(bottom = pageBottom())) { CommandBar(commands) }
}

/** A time of the day in the Display role. Where the day has two halves, which one is small beside it. */
@Composable
private fun TimeOfDay(hour: Int, minute: Int, color: Color = LocalContentColor.current) {
    val tokens = Brise.tokens
    val context = LocalContext.current
    val (time, half) = context.timeOfDay(hour, minute)
    Row(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(tokens.space2)) {
        Text(time, Modifier.alignByBaseline(), tokens.typeDisplay.tabular, color, maxLines = 1)
        if (half != null) Text(half, Modifier.alignByBaseline(), tokens.typeTitle, color, maxLines = 1)
    }
}

@Composable
private fun Alarms(state: ClockState, zone: ZoneId, onOpen: (Alarm) -> Unit, onTurn: (Alarm, Boolean) -> Unit) {
    val tokens = Brise.tokens
    val context = LocalContext.current
    if (state.alarms.isEmpty()) Text(stringResource(R.string.no_alarms), color = tokens.colorTextSecondary)
    state.alarms.forEach { alarm ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).pressable({ onOpen(alarm) })) {
                // The ones that will sound stand out.
                TimeOfDay(alarm.hour, alarm.minute, if (alarm.on) tokens.colorTextPrimary else tokens.colorTextSecondary)
                val snoozed = alarm.snoozedUntil?.atZone(zone)?.let { stringResource(R.string.snoozed_until, context.spell(it.hour, it.minute)) }
                Text(listOf(alarm.label, snoozed ?: context.spell(alarm.days)).filter(String::isNotEmpty).joinToString(" · "), style = tokens.typeCaption, color = tokens.colorTextSecondary)
            }
            Switch(stringResource(R.string.alarm_at, context.spell(alarm.hour, alarm.minute)), alarm.on, { onTurn(alarm, it) })
        }
    }
}

@Composable
private fun World(cities: List<String>, time: Time, onCity: (City) -> Unit) {
    val context = LocalContext.current
    val now by ticking(Unit, time::now) { MINUTE - it.toEpochMilli() % MINUTE }
    val here = time.zone()
    @Composable fun Row(city: City, detail: String, onClick: (() -> Unit)?) {
        val there = now.atZone(if (onClick == null) here else ZoneId.of(city.zone))
        val tokens = Brise.tokens
        Row(Modifier.fillMaxWidth().then(if (onClick == null) Modifier else Modifier.pressable(onClick)), Arrangement.spacedBy(tokens.space3), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(city.name, style = tokens.typeTitle)
                Text(detail, style = tokens.typeCaption, color = tokens.colorTextSecondary)
            }
            TimeOfDay(there.hour, there.minute)
        }
    }
    Row(context.city(here.id), stringResource(R.string.here), null)
    cities.map(context::city).forEach { city -> Row(city, context.distance(city.zone, now, here)) { onCity(city) } }
}

@Composable
private fun TimerPage(state: ClockState, model: ClockModel, time: Time, onStarted: () -> Unit) {
    val tokens = Brise.tokens
    val timer = state.timer
    if (timer == null) {
        Column(verticalArrangement = Arrangement.spacedBy(tokens.tileGap)) {
            LENGTHS.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(tokens.tileGap)) { row.forEach { Length(it) { model.startTimer(it * 60_000L); onStarted() } } }
            }
        }
        return
    }
    // The block is about as tall as the screen is wide, and moves one pixel at a time.
    val steps = LocalWindowInfo.current.containerSize.width.coerceAtLeast(1)
    val now by ticking(timer, time::sinceStart) { timer.nextChange(it, steps) }
    val left by remember(timer) { derivedStateOf { spellTimer(timer.left(now)) } }
    EmptyingBlock({ timer.share(now) }, Modifier.fillMaxWidth().aspectRatio(1f)) { Text(left, style = tokens.typeNumber, maxLines = 1) }
    val ended by remember(timer) { derivedStateOf { timer.ended(now) } }
    if (ended) Two(stringResource(R.string.stop), { model.stop(Sounding.Timer) }, stringResource(R.string.one_more_minute)) { model.later(Sounding.Timer) }
    else Two(stringResource(if (timer.running) R.string.pause else R.string.resume), model::holdTimer, stringResource(R.string.cancel), model::cancelTimer)
}

/** A Small Tile that starts a timer. */
@Composable
private fun RowScope.Length(minutes: Int, onClick: () -> Unit) {
    val tokens = Brise.tokens
    val label = stringResource(R.string.start_minutes, minutes)
    Column(
        Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = label }.pressable(onClick, tile = true).background(tokens.colorAccentFill, tokens.shapeSurface).aspectRatio(1f),
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        Text("$minutes", style = tokens.typePivot, color = tokens.colorTextOnAccent)
        Text(stringResource(R.string.minutes), style = tokens.typeCaption, color = tokens.colorTextOnAccent)
    }
}

@Composable
private fun StopwatchPage(state: ClockState, model: ClockModel, time: Time) {
    val tokens = Brise.tokens
    val watch = state.stopwatch
    Passed(watch, time)
    Two(
        stringResource(if (watch.running) R.string.stop else R.string.start), if (watch.running) model::stopStopwatch else model::startStopwatch,
        if (watch.running) stringResource(R.string.lap) else stringResource(R.string.reset).takeIf { watch.passed > 0 }, if (watch.running) model::lap else model::resetStopwatch,
    )
    watch.lapLengths().forEach { (number, length) ->
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            val numbers: TextStyle = tokens.typeTitle.tabular
            Text(stringResource(R.string.lap_number, number), style = numbers)
            Text(spellStopwatch(length), style = numbers, color = tokens.colorTextSecondary)
        }
    }
}

/** Apart from the page, so that the laps and the buttons are not composed again ten times a second. */
@Composable
private fun Passed(watch: Stopwatch, time: Time) {
    val now by ticking(watch, time::sinceStart, watch::nextChange)
    Text(spellStopwatch(watch.passed(now)), Modifier.padding(top = Brise.tokens.space6), Brise.tokens.typeNumber, maxLines = 1)
}

/** Two buttons side by side. Without the second, the first keeps its place. */
@Composable
private fun Two(first: String, onFirst: () -> Unit, second: String?, onSecond: () -> Unit) {
    val gap = Brise.tokens.space2
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(gap)) {
        Button(first, onFirst, Modifier.weight(1f))
        if (second == null) Box(Modifier.weight(1f)) else Button(second, onSecond, Modifier.weight(1f), outlined = true)
    }
}

/**
 * A value read again only when what is shown of it changes: [next] says how long until then, or null for
 * never. Out of sight, nothing is read and the phone is not woken.
 */
@Composable
private fun <T> ticking(key: Any?, read: () -> T, next: (T) -> Long?): State<T> {
    val value = remember(key) { mutableStateOf(read()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(key, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value.value = read()
                delay(next(value.value) ?: break)
            }
        }
    }
    return value
}
