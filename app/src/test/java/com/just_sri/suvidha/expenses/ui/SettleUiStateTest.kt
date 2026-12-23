package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.domain.SettlementMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettleUiStateTest {
    private val context = SettleContext("Aman", "INR", 5_000L)

    private fun inputs(
        amount: String = "50", upi: String? = "aman.k@okaxis", editing: Boolean = false, draft: String = "",
        step: SettleStep = SettleStep.FORM, method: SettlementMethod? = null, isBusy: Boolean = false,
    ): SettleInputs = SettleInputs(amount, upi, editing, draft, step, method, isBusy)

    @Test
    fun fullAmountSettlesEverything() {
        val actualState: SettleUiState = buildSettleUiState(context, inputs())
        assertEquals("Settle up with Aman", actualState.heading)
        assertEquals("You owe ₹50. Change the amount to pay part of it.", actualState.subtitle)
        assertEquals("Settles everything with Aman", actualState.hintText)
        assertEquals(SummaryTone.OWED, actualState.hintTone)
        assertEquals("Pay ₹50 with UPI app", actualState.payLabel)
        assertTrue(actualState.canPayByUpi)
    }

    @Test
    fun partialAmountShowsWhatIsStillOwed() {
        val actualState: SettleUiState = buildSettleUiState(context, inputs(amount = "20"))
        assertEquals("₹30 still owed after this", actualState.hintText)
        assertEquals("Your balance updates when Aman approves", actualState.doneLine)
    }

    @Test
    fun overpayingWarnsAndStillAllowsPaying() {
        val actualState: SettleUiState = buildSettleUiState(context, inputs(amount = "65"))
        assertEquals("That's ₹15 more than you owe. Aman will owe you the difference.", actualState.hintText)
        assertEquals(SummaryTone.ERROR, actualState.hintTone)
        assertTrue(actualState.canPayByUpi)
    }

    @Test
    fun noAmountCannotPay() {
        val actualState: SettleUiState = buildSettleUiState(context, inputs(amount = ""))
        assertEquals("Enter an amount", actualState.hintText)
        assertFalse(actualState.canPayByUpi)
        assertFalse(actualState.canPayCash)
    }

    @Test
    fun anInvalidUpiIdBlocksUpiButNotCash() {
        val actualState: SettleUiState = buildSettleUiState(context, inputs(upi = null, editing = true, draft = "not an id"))
        assertEquals("Enter a UPI ID like name@bank", actualState.upiError)
        assertFalse(actualState.canPayByUpi)
        assertTrue(actualState.canPayCash)
    }

    @Test
    fun aMissingUpiIdIsNotAnErrorUntilTyped() {
        val actualState: SettleUiState = buildSettleUiState(context, inputs(upi = null, editing = true, draft = ""))
        assertNull(actualState.upiError)
        assertFalse(actualState.canPayByUpi)
    }

    @Test
    fun otherCurrenciesHideUpi() {
        val actualState: SettleUiState = buildSettleUiState(SettleContext("Aman", "USD", 5_000L), inputs())
        assertFalse(actualState.showsUpi)
        assertFalse(actualState.canPayByUpi)
        assertTrue(actualState.canPayCash)
    }

    @Test
    fun busySheetCannotPayAgain() {
        val actualState: SettleUiState = buildSettleUiState(context, inputs(isBusy = true))
        assertFalse(actualState.canPayByUpi)
        assertFalse(actualState.canPayCash)
    }

    @Test
    fun confirmAndDoneTextsUseTheAmountPaid() {
        val actualState: SettleUiState = buildSettleUiState(context, inputs(amount = "50.5", step = SettleStep.DONE, method = SettlementMethod.UPI))
        assertEquals("Did your ₹50.50 payment go through?", actualState.confirmTitle)
        assertEquals("UPI settlement ✓", actualState.doneCardTitle)
        assertEquals("₹50.50", actualState.doneCardAmount)
        assertEquals("Waiting for Aman to approve", actualState.doneCardSubtitle)
    }
}
