package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.just_sri.suvidha.expenses.constants.FALLBACK_STATUS_BAR_TOP

/** Keeps a page clear of the status and navigation bars. Apply once at the root; pages do not add their own. */
internal fun Modifier.safeView(): Modifier = statusBarsPadding().navigationBarsPadding()

/** The real status bar height on this device, falling back when the system reports none. */
@Composable
internal fun statusBarTopPadding(): Dp {
    val density = LocalDensity.current
    val measured: Dp = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
    return if (measured > 0.dp) measured else FALLBACK_STATUS_BAR_TOP
}
