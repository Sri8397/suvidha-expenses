package com.just_sri.suvidha.expenses.domain

import com.just_sri.suvidha.expenses.constants.currencySymbol
import com.just_sri.suvidha.expenses.constants.groupIndian
import com.just_sri.suvidha.expenses.constants.money
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * The one way an amount in a currency's minor unit is written for people: "₹308.50", "₹500", "₹1,13,882.50".
 * Screens, chat cards and notifications all use it, so the same amount never reads two ways.
 */
internal fun minorAmountText(amountMinor: Long, currencyCode: String): String =
    currencySymbol(currencyCode) + money(SharedSplitMoney.format(amountMinor, currencyCode).toDouble())

private const val LAKH: Long = 1_00_000L
private const val CRORE: Long = 1_00_00_000L

/**
 * A short amount for list badges, where space is tight: whole units rounded half up ("₹24,501"),
 * and from one lakh up in lakh or crore with two decimals ("₹1.14L", "₹2.50Cr"). Detail screens keep [minorAmountText].
 */
internal fun compactAmountText(amountMinor: Long, currencyCode: String): String {
    val whole: Long = BigDecimal.valueOf(amountMinor, SharedSplitMoney.digits(currencyCode)).setScale(0, RoundingMode.HALF_UP).longValueExact()
    val sign: String = if (whole < 0L) "-" else ""
    val size: Long = abs(whole)
    val symbol: String = currencySymbol(currencyCode)
    return when {
        size >= CRORE -> sign + symbol + scaledText(size, CRORE) + "Cr"
        size >= LAKH -> sign + symbol + scaledText(size, LAKH) + "L"
        else -> sign + symbol + groupIndian(size)
    }
}

private fun scaledText(size: Long, unit: Long): String = BigDecimal.valueOf(size).divide(BigDecimal.valueOf(unit), 2, RoundingMode.HALF_UP).toPlainString()
