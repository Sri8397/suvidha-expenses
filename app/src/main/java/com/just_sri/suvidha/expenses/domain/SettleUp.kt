package com.just_sri.suvidha.expenses.domain

import java.math.BigDecimal

internal enum class SettleHintKind { ENTER_AMOUNT, PARTIAL, FULL, OVERPAY }

/** What paying [payMinor] does to a debt of [owedMinor]. [differenceMinor] is the amount still owed, or the amount over. */
internal data class SettleHint(val kind: SettleHintKind, val differenceMinor: Long)

internal fun settleHint(owedMinor: Long, payMinor: Long): SettleHint = when {
    payMinor <= 0L -> SettleHint(SettleHintKind.ENTER_AMOUNT, 0L)
    payMinor < owedMinor -> SettleHint(SettleHintKind.PARTIAL, owedMinor - payMinor)
    payMinor == owedMinor -> SettleHint(SettleHintKind.FULL, 0L)
    else -> SettleHint(SettleHintKind.OVERPAY, payMinor - owedMinor)
}

/**
 * How a settlement is written in the chat. A settlement is stored as an even split paid by whoever settles, for twice
 * the amount paid. The other side then owes exactly the amount paid, so the debt cancels on both phones with no new
 * message type, and cancelling the entry undoes it for both.
 */
internal enum class SettlementMethod(val title: String) {
    UPI("UPI settlement"),
    CASH("Cash settlement"),
}

internal fun settlementMethodOf(title: String): SettlementMethod? = SettlementMethod.values().firstOrNull { it.title == title.trim() }

/** The split total that makes the other person owe exactly [paidMinor]. */
internal fun settlementSplitTotalMinor(paidMinor: Long): Long = paidMinor * 2

/** The most one settlement can be, so its split total still fits what a chat card can carry. */
internal const val MAX_SETTLEMENT_MINOR: Long = DirectChatWire.MAX_AMOUNT_MINOR / 2

/** An amount as it is typed in a field: "50", "50.5", "1234.25"; no symbol, no grouping, no trailing zeros. */
internal fun editableAmountText(amountMinor: Long, currencyCode: String): String {
    val plain: String = SharedSplitMoney.format(amountMinor, currencyCode)
    return if ('.' in plain) plain.trimEnd('0').trimEnd('.') else plain
}

/** The amount the UPI link carries, exact to the currency's minor unit. */
internal fun upiAmount(amountMinor: Long, currencyCode: String): Double = BigDecimal.valueOf(amountMinor, SharedSplitMoney.digits(currencyCode)).toDouble()
