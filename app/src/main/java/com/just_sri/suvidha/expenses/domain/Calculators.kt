package com.just_sri.suvidha.expenses.domain

import kotlin.math.pow

private const val PERCENT_DIVISOR: Double = 100.0
private const val MONTHS_PER_YEAR: Double = 12.0

/** Standard loan maths; the EMI formula is P·r·(1+r)^n / ((1+r)^n − 1) with r the monthly rate. */
internal object LoanCalculator {
    fun monthlyPayment(principal: Double, annualRatePercent: Double, months: Int): Double {
        if (principal <= 0.0 || months <= 0) return 0.0
        val monthlyRate: Double = annualRatePercent / PERCENT_DIVISOR / MONTHS_PER_YEAR
        if (monthlyRate == 0.0) return principal / months
        val growth: Double = (1 + monthlyRate).pow(months)
        return principal * monthlyRate * growth / (growth - 1)
    }

    fun totalInterest(principal: Double, annualRatePercent: Double, months: Int): Double =
        monthlyPayment(principal, annualRatePercent, months) * months - principal.coerceAtLeast(0.0)
}
