package org.cobogos.brise

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max

/** Where a page starts: below the status bar, and never closer to the top than the design asks. */
@Composable
fun pageTop(): Dp = max(Brise.tokens.space8, statusTop() + Brise.tokens.space3)

/** The room the status bar takes. What scrolls ends below it, so that nothing passes under its icons. */
@Composable
fun statusTop(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

/** The room the navigation bar takes. A page draws behind it and ends its content above it. */
@Composable
fun pageBottom(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
