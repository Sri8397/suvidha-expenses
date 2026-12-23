package com.just_sri.suvidha.expenses.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettleUpTest {
    @Test
    fun noAmountAsksForOne() {
        assertEquals(SettleHint(SettleHintKind.ENTER_AMOUNT, 0L), settleHint(5_000L, 0L))
    }

    @Test
    fun payingPartReportsWhatIsStillOwed() {
        assertEquals(SettleHint(SettleHintKind.PARTIAL, 3_000L), settleHint(5_000L, 2_000L))
    }

    @Test
    fun payingTheWholeDebtSettlesIt() {
        assertEquals(SettleHint(SettleHintKind.FULL, 0L), settleHint(5_000L, 5_000L))
    }

    @Test
    fun payingMoreReportsTheDifference() {
        assertEquals(SettleHint(SettleHintKind.OVERPAY, 1_500L), settleHint(5_000L, 6_500L))
    }

    @Test
    fun settlementSplitMakesTheOtherSideOweExactlyWhatWasPaid() {
        val inputPaidMinor: Long = 5_001L
        val actualOwedMinor: Long = settlementSplitTotalMinor(inputPaidMinor) / 2
        assertEquals(inputPaidMinor, actualOwedMinor)
    }

    @Test
    fun settlementMethodsAreRecognisedByTitle() {
        assertEquals(SettlementMethod.UPI, settlementMethodOf("UPI settlement"))
        assertEquals(SettlementMethod.CASH, settlementMethodOf(" Cash settlement "))
        assertNull(settlementMethodOf("Dinner"))
    }

    @Test
    fun editableAmountDropsTrailingZeros() {
        assertEquals("50", editableAmountText(5_000L, "INR"))
        assertEquals("50.5", editableAmountText(5_050L, "INR"))
        assertEquals("0.05", editableAmountText(5L, "INR"))
        assertEquals("100", editableAmountText(10_000L, "INR"))
    }

    @Test
    fun upiAmountKeepsTwoDecimals() {
        assertEquals(50.5, upiAmount(5_050L, "INR"), 0.0)
    }
}
