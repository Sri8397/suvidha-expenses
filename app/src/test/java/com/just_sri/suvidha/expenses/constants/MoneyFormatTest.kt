package com.just_sri.suvidha.expenses.constants

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatTest {
    @Test
    fun money_wholeRupees_hasNoDecimals() {
        val inputAmount: Double = 500.0
        val actualText: String = money(inputAmount)
        val expectedText: String = "500"
        assertEquals(expectedText, actualText)
    }

    @Test
    fun money_lakhAmountWithPaisa_groupsTheIndianWayAndKeepsTwoDecimals() {
        val inputAmount: Double = 113882.5
        val actualText: String = money(inputAmount)
        val expectedText: String = "1,13,882.50"
        assertEquals(expectedText, actualText)
    }

    @Test
    fun money_croreAmount_groupsInPairs() {
        val inputAmount: Double = 12345678.0
        val actualText: String = money(inputAmount)
        val expectedText: String = "1,23,45,678"
        assertEquals(expectedText, actualText)
    }

    @Test
    fun money_thousand_hasOneGroup() {
        val inputAmount: Double = 1200.0
        val actualText: String = money(inputAmount)
        val expectedText: String = "1,200"
        assertEquals(expectedText, actualText)
    }

    @Test
    fun money_negativeAmount_keepsTheSignBeforeTheDigits() {
        val inputAmount: Double = -1050.25
        val actualText: String = money(inputAmount)
        val expectedText: String = "-1,050.25"
        assertEquals(expectedText, actualText)
    }

    @Test
    fun money_floatingPointDrift_roundsToWholePaisa() {
        val inputAmount: Double = 0.1 + 0.2
        val actualText: String = money(inputAmount)
        val expectedText: String = "0.30"
        assertEquals(expectedText, actualText)
    }

    @Test
    fun money_negativeValueThatRoundsToZero_hasNoSign() {
        val inputAmount: Double = -0.001
        val actualText: String = money(inputAmount)
        val expectedText: String = "0"
        assertEquals(expectedText, actualText)
    }

    @Test
    fun groupIndian_smallNumber_isUnchanged() {
        val inputWhole: Long = 999L
        val actualText: String = groupIndian(inputWhole)
        val expectedText: String = "999"
        assertEquals(expectedText, actualText)
    }
}
