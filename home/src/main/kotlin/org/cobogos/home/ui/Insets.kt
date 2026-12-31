package org.cobogos.home.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import org.cobogos.brise.Brise

/** Where a page starts: below the status bar, and never closer to the top than the design asks. */
@Composable
internal fun pageTop(): Dp = max(Brise.tokens.space8, WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + Brise.tokens.space3)

/** The room the navigation bar takes. A page draws behind it and ends its content above it. */
@Composable
internal fun pageBottom(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
