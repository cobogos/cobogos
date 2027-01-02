package org.cobogos.phone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import org.cobogos.brise.Brise
import org.cobogos.brise.Button
import org.cobogos.brise.FittedText
import org.cobogos.brise.Text
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pageTop
import org.cobogos.brise.pressable
import org.cobogos.brise.shapeSurface
import org.cobogos.phone.EmergencyNumber
import org.cobogos.phone.Help
import org.cobogos.phone.R

/** How long a block waits for the second touch, in milliseconds. */
private const val WAITS = 4000L

/** What the screen asks of the phone. */
interface EmergencyAsks {
    fun isEmergency(number: String): Boolean
    /** [offered] is one of the blocks, and not a number that was written. */
    fun call(number: String, offered: Boolean)
    fun key(key: Char)
    /** What the owner wrote for whoever helps. Null when no app has it. */
    val information: (() -> Unit)?
}

/** Calls for help, over the lock screen too. It calls no other number. */
@Composable
fun EmergencyScreen(offered: List<EmergencyNumber>, asks: EmergencyAsks, first: String = "") {
    val tokens = Brise.tokens
    var written by rememberSaveable { mutableStateOf(first) }
    var refused by rememberSaveable { mutableStateOf(false) }
    var armed by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(armed) { if (armed != null) { delay(WAITS); armed = null } }
    val write = { number: String -> written = number; refused = false; armed = null }
    Column(
        Modifier.fillMaxSize().background(tokens.colorBackground).verticalScroll(rememberScrollState())
            .padding(start = tokens.space5, top = pageTop(), end = tokens.space5, bottom = pageBottom() + tokens.space4),
        Arrangement.spacedBy(tokens.space3),
    ) {
        FittedText(stringResource(R.string.emergency_title), Modifier.semantics { heading() })
        if (offered.isNotEmpty()) Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(tokens.tileGap)) {
            offered.forEach { one ->
                val waits = armed == one.number
                val color = if (waits) tokens.colorTextOnAccent else tokens.colorTextPrimary
                Column(
                    Modifier
                        .weight(1f)
                        .pressable({ if (waits) { armed = null; asks.call(one.number, true) } else armed = one.number }, tile = true)
                        .background(if (waits) tokens.colorAccentFill else tokens.colorSurface, tokens.shapeSurface)
                        // Room for two lines, so that the keys do not move when what a block says gets longer.
                        .heightIn(min = tokens.sizeTouchTarget * 2 + tokens.space4)
                        .fillMaxHeight()
                        .padding(tokens.space3),
                    Arrangement.SpaceBetween,
                ) {
                    Text(one.number, style = tokens.typePivot, color = color, maxLines = 1)
                    Text(if (waits) stringResource(R.string.touch_again) else namesOf(one.help), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = tokens.typeCaption, color = color, maxLines = 2)
                }
            }
        }
        // The number keeps its place while a refusal is said, so that the keys do not move under the finger.
        Box(Modifier.fillMaxWidth(), Alignment.BottomCenter) {
            FittedText(written)
            if (refused) Text(stringResource(R.string.only_emergency), Modifier.semantics { liveRegion = LiveRegionMode.Assertive }, color = tokens.colorError)
        }
        Keypad({ asks.key(it); write(written + it) }) { if (it == '0') write("$written+") }
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.tileGap)) {
            Button(stringResource(R.string.call), {
                when {
                    written.isEmpty() -> Unit
                    asks.isEmergency(written) -> asks.call(written, false)
                    else -> { written = ""; refused = true }
                }
            }, Modifier.weight(1f))
            Erase(written, write)
        }
        asks.information?.let { open ->
            Box(Modifier.fillMaxWidth().pressable(open).heightIn(min = tokens.sizeTouchTarget), Alignment.Center) { Text(stringResource(R.string.owner_information)) }
        } ?: Spacer(Modifier)
    }
}

@Composable
private fun namesOf(help: Set<Help>): String {
    val names = help.map { stringResource(when (it) { Help.Police -> R.string.police; Help.Ambulance -> R.string.ambulance; Help.Fire -> R.string.fire }) }
    return names.ifEmpty { listOf(stringResource(R.string.emergency)) }.joinToString()
}
