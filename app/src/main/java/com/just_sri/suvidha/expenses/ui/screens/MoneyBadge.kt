package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.runtime.Composable
import com.just_sri.suvidha.expenses.ui.components.SceneBadge
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors

private const val SETTLED_MARK: String = "✓"

/** Green coin when you get money back, red when you give, a tick when nothing is open. */
@Composable
internal fun moneyBadge(net: Double, symbol: String): SceneBadge {
    val colors = LocalSuvidhaColors.current
    return when {
        net > 0.0 -> SceneBadge(symbol, colors.palette.confirm.light)
        net < 0.0 -> SceneBadge(symbol, colors.danger)
        else -> SceneBadge(SETTLED_MARK, colors.palette.accent.base)
    }
}
