package com.just_sri.suvidha.expenses.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CalculatorsTest {
    @Test
    fun emiMatchesStandardFormulaForAKnownLoan() {
        val inputPrincipal: Double = 100_000.0
        val inputRatePercent: Double = 12.0
        val inputMonths: Int = 12
        val actualPayment: Double = LoanCalculator.monthlyPayment(inputPrincipal, inputRatePercent, inputMonths)
        val expectedPayment: Double = 8884.88
        assertEquals(expectedPayment, actualPayment, 0.01)
    }

    @Test
    fun zeroRateDividesPrincipalEvenly() {
        val actualPayment: Double = LoanCalculator.monthlyPayment(1_200.0, 0.0, 12)
        assertEquals(100.0, actualPayment, 0.0001)
    }

    @Test
    fun invalidInputGivesZeroPayment() {
        assertEquals(0.0, LoanCalculator.monthlyPayment(0.0, 12.0, 12), 0.0001)
        assertEquals(0.0, LoanCalculator.monthlyPayment(1_000.0, 12.0, 0), 0.0001)
    }

    @Test
    fun totalInterestIsTotalPaidMinusPrincipal() {
        val actualInterest: Double = LoanCalculator.totalInterest(100_000.0, 12.0, 12)
        val expectedInterest: Double = 6_618.56
        assertEquals(expectedInterest, actualInterest, 0.05)
    }
}
