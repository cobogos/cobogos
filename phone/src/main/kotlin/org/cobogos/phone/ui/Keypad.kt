package org.cobogos.phone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import org.cobogos.brise.Brise
import org.cobogos.brise.LocalContentColor
import org.cobogos.brise.Text
import org.cobogos.brise.pressable
import org.cobogos.brise.shapeControl
import org.cobogos.phone.R

private val KEYS = listOf('1' to "", '2' to "ABC", '3' to "DEF", '4' to "GHI", '5' to "JKL", '6' to "MNO", '7' to "PQRS", '8' to "TUV", '9' to "WXYZ", '*' to "", '0' to "+", '#' to "")

/** The keys, from edge to edge. Holding the 0 gives a +, and holding the 1 calls the voicemail, where [onHold] is given. */
@Composable
fun Keypad(onKey: (Char) -> Unit, modifier: Modifier = Modifier, fill: Color = Brise.tokens.colorSurface, quiet: Color = Brise.tokens.colorTextSecondary, onHold: ((Char) -> Unit)? = null) {
    val tokens = Brise.tokens
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(tokens.tileGap)) {
        KEYS.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(tokens.tileGap)) {
                row.forEach { (key, letters) ->
                    val held = if (onHold != null && (key == '0' || key == '1')) ({ onHold(key) }) else null
                    Column(
                        Modifier
                            .weight(1f)
                            .pressable({ onKey(key) }, tile = true, onHold = held, onHoldLabel = if (held == null) null else stringResource(if (key == '0') R.string.plus else R.string.voicemail))
                            .background(fill, tokens.shapeControl)
                            .height(tokens.sizeTouchTarget + tokens.space5),
                        Arrangement.Center,
                        Alignment.CenterHorizontally,
                    ) {
                        Text(key.toString(), style = tokens.typePivot, color = LocalContentColor.current, maxLines = 1)
                        if (letters.isNotEmpty()) Text(letters, style = tokens.typeCaption, color = quiet, maxLines = 1)
                    }
                }
            }
        }
    }
}
