package org.cobogos.phone.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.cobogos.brise.Brise
import org.cobogos.brise.BriseIcons
import org.cobogos.brise.Icon
import org.cobogos.brise.pressable
import org.cobogos.phone.R

/** Erases the last digit, or all of them when held. Not there with nothing to erase. */
@Composable
internal fun RowScope.Erase(written: String, onWritten: (String) -> Unit) {
    if (written.isEmpty()) return
    Box(Modifier.pressable({ onWritten(written.dropLast(1)) }, onHoldLabel = stringResource(R.string.erase_all), onHold = { onWritten("") }).size(Brise.tokens.sizeTouchTarget), Alignment.Center) {
        Icon(BriseIcons.Erase, label = stringResource(R.string.erase))
    }
}
