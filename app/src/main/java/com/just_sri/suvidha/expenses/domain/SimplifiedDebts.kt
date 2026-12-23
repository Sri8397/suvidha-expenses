package com.just_sri.suvidha.expenses.domain

/** One payment in the fewest-payments plan: [fromMemberId] pays [toMemberId] [amountMinor]. */
internal data class SimplifiedTransfer(val fromMemberId: String, val toMemberId: String, val amountMinor: Long)

/**
 * The fewest payments that settle a group, from each member's net balance (positive: is owed, negative: owes).
 * The biggest debtor pays the biggest creditor first; ties go to the lower member ID, so every phone shows the same plan.
 * Each payment settles at least one person completely, so there are never more than (people - 1) payments.
 */
internal fun simplifyDebts(balanceByMemberId: Map<String, Long>): List<SimplifiedTransfer> {
    val creditors: MutableList<Pair<String, Long>> = ordered(balanceByMemberId.filterValues { it > 0L })
    val debtors: MutableList<Pair<String, Long>> = ordered(balanceByMemberId.filterValues { it < 0L }.mapValues { -it.value })
    val transfers: MutableList<SimplifiedTransfer> = mutableListOf()
    var creditorIndex = 0
    var debtorIndex = 0
    while (creditorIndex < creditors.size && debtorIndex < debtors.size) {
        val amount: Long = minOf(creditors[creditorIndex].second, debtors[debtorIndex].second)
        transfers.add(SimplifiedTransfer(debtors[debtorIndex].first, creditors[creditorIndex].first, amount))
        creditors[creditorIndex] = creditors[creditorIndex].first to creditors[creditorIndex].second - amount
        debtors[debtorIndex] = debtors[debtorIndex].first to debtors[debtorIndex].second - amount
        if (creditors[creditorIndex].second == 0L) creditorIndex++
        if (debtors[debtorIndex].second == 0L) debtorIndex++
    }
    return transfers
}

private fun ordered(amounts: Map<String, Long>): MutableList<Pair<String, Long>> =
    amounts.map { it.key to it.value }.sortedWith(compareByDescending<Pair<String, Long>> { it.second }.thenBy { it.first }).toMutableList()
