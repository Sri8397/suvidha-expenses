package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.domain.SpendLimitConfig
import com.just_sri.suvidha.expenses.domain.SpendPeriod
import com.just_sri.suvidha.expenses.domain.SpendingProgress
import com.just_sri.suvidha.expenses.domain.SpendingTone
import com.just_sri.suvidha.expenses.ui.ChatConversation
import com.just_sri.suvidha.expenses.ui.SETTLED_BALANCE_LIMIT
import com.just_sri.suvidha.expenses.ui.components.MASKED_AMOUNT
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol
import kotlin.math.abs

/** Totals across friends and groups in one currency. Both sides are positive amounts. */
internal data class BalanceTotals(val owedToYou: Double, val youOwe: Double) {
    val net: Double get() = owedToYou - youOwe
}

/** Everything the Home hero draws, already formatted. With amounts hidden every figure is a mask. */
internal data class HomeHeroUiState(val label: String, val netText: String, val owedText: String, val oweText: String, val isHidden: Boolean) {
    val eyeLabel: String get() = if (isHidden) "Show amounts" else "Hide amounts"
}

/** The spending card for one period, already formatted. */
internal data class SpendingCardUiState(val caption: String, val amountText: String, val recordsText: String, val isOver: Boolean)

/** Conversations with money still open in [currencyCode], largest first. */
internal fun openBalances(conversations: List<ChatConversation>, currencyCode: String): List<ChatConversation> =
    conversations.filter { it.currencyCode == currencyCode && abs(it.balance) >= SETTLED_BALANCE_LIMIT }.sortedByDescending { abs(it.balance) }

internal fun balanceTotals(open: List<ChatConversation>): BalanceTotals =
    BalanceTotals(open.filter { it.balance > 0 }.sumOf { it.balance }, open.filter { it.balance < 0 }.sumOf { -it.balance })

internal fun homeHeroState(totals: BalanceTotals, currencyCode: String, isHidden: Boolean): HomeHeroUiState {
    val symbol: String = currencySymbol(currencyCode)
    return HomeHeroUiState(
        label = heroLabel(totals.net),
        netText = if (isHidden) "$symbol $MASKED_AMOUNT" else signedAmount(totals.net, symbol),
        owedText = if (isHidden) MASKED_AMOUNT else formatAmount(symbol, totals.owedToYou),
        oweText = if (isHidden) MASKED_AMOUNT else formatAmount(symbol, totals.youOwe),
        isHidden = isHidden
    )
}

private fun heroLabel(net: Double): String = when {
    net > SETTLED_BALANCE_LIMIT -> "Overall, you are owed"
    net < -SETTLED_BALANCE_LIMIT -> "Overall, you owe"
    else -> "All settled up"
}

private fun signedAmount(value: Double, currencySymbol: String): String {
    val sign: String = when {
        value > 0.0 -> "+"
        value < 0.0 -> "-"
        else -> ""
    }
    return sign + formatAmount(currencySymbol, abs(value))
}

internal fun approvalsBannerTitle(count: Int): String = if (count == 1) "1 split needs your approval" else "$count splits need your approval"

/** The short word on a spending period chip. */
internal val SpendPeriod.chipLabel: String
    get() = when (this) {
        SpendPeriod.DAILY -> "Day"
        SpendPeriod.MONTHLY -> "Month"
        SpendPeriod.YEARLY -> "Year"
    }

internal fun spendingCardState(period: SpendPeriod, spent: Double, records: Int, config: SpendLimitConfig, symbol: String, isHidden: Boolean): SpendingCardUiState {
    val target: Double = config.amountFor(period)
    val isOver: Boolean = config.isEnabled && SpendingProgress(period, spent, target).tone == SpendingTone.EXCEEDED
    val caption: String = when {
        !config.isEnabled -> "${period.label} spend"
        isOver -> "${period.label} spend · over the ${formatAmount(symbol, target)} target"
        else -> "${period.label} spend vs ${formatAmount(symbol, target)} target"
    }
    return SpendingCardUiState(caption, if (isHidden) "$symbol $MASKED_AMOUNT" else formatAmount(symbol, spent), "logged across $records ${if (records == 1) "record" else "records"}", isOver)
}
