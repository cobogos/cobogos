package org.cobogos.phone.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay
import org.cobogos.brise.Answer
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcon
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.FittedText
import org.cobogos.brise.Icon
import org.cobogos.brise.LocalContentColor
import org.cobogos.brise.Text
import org.cobogos.brise.fillQuietOnAccent
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pageTop
import org.cobogos.brise.pressable
import org.cobogos.brise.shapeControl
import org.cobogos.brise.shapeSurface
import org.cobogos.brise.tabular
import org.cobogos.phone.Call
import org.cobogos.phone.CallModel
import org.cobogos.phone.Calls
import org.cobogos.phone.R
import org.cobogos.phone.Stage
import org.cobogos.phone.spellLength

private const val SECOND = 1000L

/** A call: the whole screen in the Accent, and the name of the person as its title. */
@Composable
fun CallScreen(calls: Calls, model: CallModel, now: () -> Instant = Instant::now, onAdd: () -> Unit) {
    val tokens = Brise.tokens
    val call = calls.front ?: return
    var keys by remember(call.id) { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    var tones by remember(call.id) { mutableStateOf("") }
    val spoken = call.stage == Stage.Active || call.stage == Stage.Held || call.stage == Stage.Dialing
    val keypad = keys && spoken
    BackHandler(keypad) { keys = false }
    CompositionLocalProvider(LocalContentColor provides tokens.colorTextOnAccent) {
        Column(
            Modifier.fillMaxSize().background(tokens.colorAccentFill).padding(start = tokens.space5, top = pageTop(), end = tokens.space5, bottom = pageBottom() + tokens.space5),
            Arrangement.spacedBy(tokens.space6),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(tokens.space2)) {
                Text(stateOf(call, now), style = tokens.typeTitle.tabular, maxLines = 1)
                FittedText(nameOf(call), Modifier.semantics { heading() })
                Text(if (keypad) tones else if (call.name == null) "" else call.number, style = tokens.typeTitle, maxLines = 1)
            }
            calls.behind?.let { Behind(it, model) }
            Spacer(Modifier.weight(1f))
            if (keypad) {
                Keypad({ tones += it; model.tone(it) }, fill = tokens.fillQuietOnAccent, quiet = tokens.colorTextOnAccent)
            } else if (spoken) {
                Controls(calls, call, model, more, { more = !more }, { keys = true }, onAdd)
            }
            when (call.stage) {
                Stage.Incoming -> Row(horizontalArrangement = Arrangement.spacedBy(tokens.tileGap)) {
                    Answer(stringResource(R.string.answer), model::answer)
                    Answer(stringResource(R.string.decline), model::decline, plain = true)
                }
                Stage.Choosing -> Column(verticalArrangement = Arrangement.spacedBy(tokens.tileGap)) {
                    call.lines.forEach { line -> Row { Answer(line.name, { model.choose(line) }) } }
                    Row { Answer(stringResource(R.string.cancel), model::hangUp, plain = true) }
                }
                Stage.Over -> Unit
                else -> Row(horizontalArrangement = Arrangement.spacedBy(tokens.tileGap)) {
                    if (keypad) Answer(stringResource(R.string.hide_keypad), { keys = false }, plain = true)
                    Answer(stringResource(R.string.end_call), model::hangUp)
                }
            }
        }
    }
}

@Composable
private fun nameOf(call: Call): String = call.name ?: call.number.ifEmpty { stringResource(R.string.hidden_number) }

@Composable
private fun stateOf(call: Call, now: () -> Instant): String = when (call.stage) {
    Stage.Incoming -> stringResource(R.string.incoming_call)
    Stage.Choosing -> stringResource(R.string.call_with)
    Stage.Dialing -> stringResource(R.string.calling)
    Stage.Held -> stringResource(R.string.on_hold)
    Stage.Over -> call.why ?: stringResource(R.string.call_ended)
    Stage.Active -> call.since?.let { length(it, now) } ?: ""
}

/** Counts only while it is on screen, and wakes once a second, as the second turns. */
@Composable
private fun length(since: Instant, now: () -> Instant): String {
    fun passed() = Duration.between(since, now()).toMillis().coerceAtLeast(0)
    var seconds by remember(since) { mutableStateOf(passed() / SECOND) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(since, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val at = passed()
                seconds = at / SECOND
                delay(SECOND - at % SECOND)
            }
        }
    }
    return spellLength(seconds)
}

/** The other call, when there are two. A touch speaks with it, and puts this one on hold. */
@Composable
private fun Behind(call: Call, model: CallModel) {
    val tokens = Brise.tokens
    Column(
        Modifier
            .fillMaxWidth()
            .pressable(model::swap, label = stringResource(R.string.speak_with, nameOf(call)), enabled = call.stage == Stage.Held)
            .background(tokens.fillQuietOnAccent, tokens.shapeControl)
            .heightIn(min = tokens.sizeTouchTarget)
            .padding(horizontal = tokens.space4, vertical = tokens.space2),
        Arrangement.Center,
    ) {
        Text(nameOf(call), style = tokens.typeTitle, maxLines = 1)
        Text(stringResource(if (call.stage == Stage.Held) R.string.on_hold else R.string.in_call), style = tokens.typeCaption)
    }
}

@Composable
private fun Controls(calls: Calls, call: Call, model: CallModel, more: Boolean, onMore: () -> Unit, onKeys: () -> Unit, onAdd: () -> Unit) {
    val tokens = Brise.tokens
    Column(verticalArrangement = Arrangement.spacedBy(tokens.tileGap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.tileGap)) {
            Control(BriseIcons.Micoff, stringResource(R.string.mute), model::mute, calls.muted)
            Control(BriseIcons.Sound, stringResource(R.string.speaker), model::speaker, calls.speaker)
            Control(BriseIcons.Keypad, stringResource(R.string.keypad), onKeys)
            Control(BriseIcons.More, stringResource(R.string.more), onMore, more)
        }
        if (more) Row(horizontalArrangement = Arrangement.spacedBy(tokens.tileGap)) {
            Control(BriseIcons.Pause, stringResource(R.string.hold), model::hold, call.stage == Stage.Held, call.canHold)
            Control(BriseIcons.Addperson, stringResource(R.string.add_call), onAdd, enabled = calls.behind == null && call.stage != Stage.Dialing)
            Spacer(Modifier.weight(2f).padding(start = tokens.tileGap))
        }
    }
}

/** One that is on is solid. One without [on] is not a switch. */
@Composable
private fun RowScope.Control(icon: BriseIcon, label: String, onClick: () -> Unit, on: Boolean? = null, enabled: Boolean = true) {
    val tokens = Brise.tokens
    val color = (if (on == true) tokens.colorAccentFill else tokens.colorTextOnAccent).let { if (enabled) it else it.copy(alpha = tokens.tileReceded) }
    Column(
        Modifier
            .weight(1f)
            .then(if (on == null) Modifier else Modifier.semantics { toggleableState = ToggleableState(on) })
            .pressable(onClick, enabled = enabled)
            .background(if (on == true) tokens.colorTextOnAccent else tokens.fillQuietOnAccent, tokens.shapeSurface)
            .aspectRatio(1f),
        Arrangement.spacedBy(tokens.space1, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        Icon(icon, color = color)
        Text(label, style = tokens.typeCaption, color = color, maxLines = 1)
    }
}
