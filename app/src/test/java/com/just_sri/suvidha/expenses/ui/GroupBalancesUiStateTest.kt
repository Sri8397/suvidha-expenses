package com.just_sri.suvidha.expenses.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GroupBalancesUiStateTest {
    private val balances: Map<String, Long> = mapOf("you" to 95_000L, "rahul" to 40_000L, "aman" to -60_000L, "vikram" to -75_000L)
    private val names: Map<String, String> = mapOf("you" to "You", "rahul" to "Rahul", "aman" to "Aman", "vikram" to "Vikram")

    private fun state(view: BalancesView, ownId: String = "you", payable: (String) -> String? = { null }): GroupBalancesUiState =
        buildGroupBalancesUiState(view, listOf("you", "rahul", "aman", "vikram"), balances, ownId, "INR", { names.getValue(it) }, payable)

    @Test
    fun netRowsShowWhoIsOwedAndWhoOwes() {
        val actualState: GroupBalancesUiState = state(BalancesView.NET)
        assertEquals(listOf("+₹950", "+₹400", "−₹600", "−₹750"), actualState.nets.map { it.amountText })
        assertEquals(listOf("is owed", "is owed", "owes", "owes"), actualState.nets.map { it.word })
        assertEquals("Who is ahead or behind overall in this group.", actualState.intro)
    }

    @Test
    fun simplifiedViewCountsThePayments() {
        val actualState: GroupBalancesUiState = state(BalancesView.SIMPLIFIED)
        assertEquals("3 payments settle everyone.", actualState.intro)
        assertEquals(listOf("Vikram pays You ₹750", "Aman pays You ₹200", "Aman pays Rahul ₹400"), actualState.transfers.map { "${it.fromName} ${it.verb} ${it.toName} ${it.amountText}" })
    }

    @Test
    fun onlyYourOwnPaymentsCanBePaid() {
        val actualState: GroupBalancesUiState = state(BalancesView.SIMPLIFIED, ownId = "aman") { toId: String -> "debt-$toId" }
        assertEquals(listOf(null, "debt-you", "debt-rahul"), actualState.transfers.map { it.payDebtUnitId })
    }

    @Test
    fun aSettledGroupSaysSo() {
        val actualState: GroupBalancesUiState = buildGroupBalancesUiState(BalancesView.SIMPLIFIED, listOf("you"), mapOf("you" to 0L), "you", "INR", { "You" }, { null })
        assertEquals("Everyone is settled up.", actualState.intro)
        assertEquals("settled", actualState.nets.first().word)
        assertNull(actualState.transfers.firstOrNull())
    }
}
