package com.just_sri.suvidha.expenses.domain

/**
 * Daily reference rates against one base: each value is how many units of that currency one unit of the base buys.
 * The base itself is always 1, so any currency converts to any other through it.
 */
internal data class ExchangeRates(val baseCode: String, val rateDate: String, val fetchedAtMillis: Long, val rates: Map<String, Double>) {
    fun rateOf(code: String): Double? = if (code == baseCode) 1.0 else rates[code]?.takeIf { it > 0.0 }
}

internal object CurrencyConversion {
    /** [amount] in [fromCode] expressed in [toCode]; null when either currency has no rate. */
    fun convert(amount: Double, fromCode: String, toCode: String, rates: ExchangeRates?): Double? {
        if (fromCode == toCode) return amount
        val fromRate: Double = rates?.rateOf(fromCode) ?: return null
        val toRate: Double = rates.rateOf(toCode) ?: return null
        return amount / fromRate * toRate
    }
}
