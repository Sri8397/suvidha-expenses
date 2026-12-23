package com.just_sri.suvidha.expenses.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SimplifiedDebtsTest {
    @Test
    fun fourPeopleNeedThreePayments() {
        val inputBalances: Map<String, Long> = mapOf("you" to 95_000L, "rahul" to 40_000L, "aman" to -60_000L, "vikram" to -75_000L)
        val actualTransfers: List<SimplifiedTransfer> = simplifyDebts(inputBalances)
        val expectedTransfers: List<SimplifiedTransfer> = listOf(
            SimplifiedTransfer("vikram", "you", 75_000L),
            SimplifiedTransfer("aman", "you", 20_000L),
            SimplifiedTransfer("aman", "rahul", 40_000L),
        )
        assertEquals(expectedTransfers, actualTransfers)
    }

    @Test
    fun everyoneEndsUpAtZero() {
        val inputBalances: Map<String, Long> = mapOf("a" to 701L, "b" to -300L, "c" to -250L, "d" to -151L)
        val actualAfter: MutableMap<String, Long> = inputBalances.toMutableMap()
        simplifyDebts(inputBalances).forEach { transfer: SimplifiedTransfer ->
            actualAfter[transfer.fromMemberId] = actualAfter.getValue(transfer.fromMemberId) + transfer.amountMinor
            actualAfter[transfer.toMemberId] = actualAfter.getValue(transfer.toMemberId) - transfer.amountMinor
        }
        assertEquals(listOf(0L, 0L, 0L, 0L), listOf("a", "b", "c", "d").map { actualAfter.getValue(it) })
    }

    @Test
    fun tiesGoToTheLowerIdFirst() {
        val actualTransfers: List<SimplifiedTransfer> = simplifyDebts(mapOf("x" to 500L, "y" to 500L, "z" to -1_000L))
        assertEquals(listOf(SimplifiedTransfer("z", "x", 500L), SimplifiedTransfer("z", "y", 500L)), actualTransfers)
    }

    @Test
    fun aSettledGroupNeedsNoPayments() {
        assertEquals(emptyList<SimplifiedTransfer>(), simplifyDebts(mapOf("a" to 0L, "b" to 0L)))
    }
}
