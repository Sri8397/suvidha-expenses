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
}
