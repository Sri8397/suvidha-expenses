package com.just_sri.suvidha.expenses.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencyConversionTest {
    private val baseCode: String = "EUR"
    private val rateDate: String = "2026-11-05"
    private val fetchedAtMillis: Long = 1_762_300_000_000L

    private fun ratesWith(vararg inputPairs: Pair<String, Double>): ExchangeRates = ExchangeRates(
        baseCode = baseCode,
        rateDate = rateDate,
        fetchedAtMillis = fetchedAtMillis,
        rates = mapOf(*inputPairs)
    )

    @Test
    fun sameCurrencyReturnsAmountEvenWithoutRates() {
        val inputAmount: Double = 12.5
        val actualAmount: Double? = CurrencyConversion.convert(inputAmount, "INR", "INR", null)
        assertEquals(12.5, actualAmount!!, 0.001)
    }

    @Test
    fun baseToOtherCurrencyMultipliesByRate() {
        val inputAmount: Double = 10.0
        val inputRates: ExchangeRates = ratesWith("INR" to 99.0)
        val expectedAmount: Double = 990.0
        val actualAmount: Double? = CurrencyConversion.convert(inputAmount, "EUR", "INR", inputRates)
        assertEquals(expectedAmount, actualAmount!!, 0.001)
    }

    @Test
    fun otherCurrencyToBaseDividesByRate() {
        val inputAmount: Double = 990.0
        val inputRates: ExchangeRates = ratesWith("INR" to 99.0)
        val expectedAmount: Double = 10.0
        val actualAmount: Double? = CurrencyConversion.convert(inputAmount, "INR", "EUR", inputRates)
        assertEquals(expectedAmount, actualAmount!!, 0.001)
    }

    @Test
    fun crossRateConvertsThroughBaseCurrency() {
        val inputAmount: Double = 100.0
        val inputRates: ExchangeRates = ratesWith("USD" to 1.1, "INR" to 99.0)
        val expectedAmount: Double = 9_000.0
        val actualAmount: Double? = CurrencyConversion.convert(inputAmount, "USD", "INR", inputRates)
        assertEquals(expectedAmount, actualAmount!!, 0.001)
    }

    @Test
    fun missingRateReturnsNull() {
        val inputAmount: Double = 10.0
        val inputRates: ExchangeRates = ratesWith("INR" to 99.0)
        val actualAmount: Double? = CurrencyConversion.convert(inputAmount, "EUR", "JPY", inputRates)
        assertNull(actualAmount)
    }

    @Test
    fun zeroTargetRateReturnsNull() {
        val inputAmount: Double = 10.0
        val inputRates: ExchangeRates = ratesWith("INR" to 0.0)
        val actualAmount: Double? = CurrencyConversion.convert(inputAmount, "EUR", "INR", inputRates)
        assertNull(actualAmount)
    }

    @Test
    fun zeroSourceRateReturnsNull() {
        val inputAmount: Double = 10.0
        val inputRates: ExchangeRates = ratesWith("USD" to 0.0, "INR" to 99.0)
        val actualAmount: Double? = CurrencyConversion.convert(inputAmount, "USD", "INR", inputRates)
        assertNull(actualAmount)
    }

    @Test
    fun differentCurrenciesWithoutRatesReturnNull() {
        val inputAmount: Double = 10.0
        val actualAmount: Double? = CurrencyConversion.convert(inputAmount, "USD", "INR", null)
        assertNull(actualAmount)
    }
}
