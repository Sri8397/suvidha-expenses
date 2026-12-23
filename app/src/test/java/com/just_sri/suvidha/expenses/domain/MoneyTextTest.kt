package com.just_sri.suvidha.expenses.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTextTest {
    @Test
    fun wholeRupeesHaveNoPaisa() {
        val actualText: String = minorAmountText(50_000L, "INR")
        assertEquals("₹500", actualText)
    }

    @Test
    fun paisaShowTwoDigits() {
        val actualText: String = minorAmountText(30_850L, "INR")
        assertEquals("₹308.50", actualText)
    }

    @Test
    fun largeAmountsUseIndianGrouping() {
        val actualText: String = minorAmountText(11_388_250L, "INR")
        assertEquals("₹1,13,882.50", actualText)
    }

    @Test
    fun compactRoundsPaisaToWholeRupees() {
        val actualText: String = compactAmountText(2_450_075L, "INR")
        assertEquals("₹24,501", actualText)
    }

    @Test
    fun compactRoundsDownBelowHalfARupee() {
        val actualText: String = compactAmountText(95_549L, "INR")
        assertEquals("₹955", actualText)
    }

    @Test
    fun compactShowsLakh() {
        val actualText: String = compactAmountText(11_388_250L, "INR")
        assertEquals("₹1.14L", actualText)
    }

    @Test
    fun compactShowsCrore() {
        val actualText: String = compactAmountText(2_500_000_000L, "INR")
        assertEquals("₹2.50Cr", actualText)
    }

    @Test
    fun compactKeepsSign() {
        val actualText: String = compactAmountText(-50_000L, "INR")
        assertEquals("-₹500", actualText)
    }
}
