package com.just_sri.suvidha.expenses.domain

import com.just_sri.suvidha.expenses.constants.currencySymbol
import com.just_sri.suvidha.expenses.constants.money

/**
 * The one way an amount in a currency's minor unit is written for people: "₹308.50", "₹500", "₹1,13,882.50".
 * Screens, chat cards and notifications all use it, so the same amount never reads two ways.
 */
internal fun minorAmountText(amountMinor: Long, currencyCode: String): String =
    currencySymbol(currencyCode) + money(SharedSplitMoney.format(amountMinor, currencyCode).toDouble())
