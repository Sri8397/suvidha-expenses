package com.just_sri.suvidha.expenses.data

import com.just_sri.suvidha.expenses.domain.SharedLedgerAction
import com.just_sri.suvidha.expenses.domain.SharedLedgerCodec
import com.just_sri.suvidha.expenses.domain.SharedSplitMoney
import com.just_sri.suvidha.expenses.domain.projectSharedLedger
import java.math.BigDecimal
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class FriendGroupTransaction(
    val debtUnitId: String,
    val eventId: String?,
    val groupId: String,
    val groupName: String,
    val currencyCode: String,
    val description: String,
    val occurredAtMillis: Long,
    val amount: Double,
    val originalAmount: Double,
    val remainingAmount: Double,
    val isSettled: Boolean,
    val remainingAmountMinor: Long,
    val originalAmountMinor: Long,
)

internal fun computeFriendGroupTransactions(
    groups: List<SharedGroupEntity>,
    members: List<SharedGroupMemberEntity>,
    events: List<SharedLedgerEventRecord>,
    links: List<SharedMemberFriendLinkEntity>,
    actorMemberId: String?,
): Map<String, List<FriendGroupTransaction>> {
    if (actorMemberId.isNullOrBlank() || groups.isEmpty() || links.isEmpty()) return emptyMap()

    val memberToFriend = links.associate { it.memberId to it.friendId }
    val membersByGroup = members.groupBy { it.groupId }
    val eventsByGroup = events.groupBy { it.groupId }
    val result = mutableMapOf<String, MutableList<FriendGroupTransaction>>()

    groups.forEach { group ->
        val groupMembers = membersByGroup[group.id].orEmpty()
        val ownerMemberId = groupMembers.find { it.role == "owner" && it.isActive }?.memberId
        val groupEvents = eventsByGroup[group.id].orEmpty()
        val domainEvents = groupEvents.mapNotNull { runCatching { SharedLedgerCodec.toDomainEvent(it) }.getOrNull() }
        val projection = projectSharedLedger(group.id, domainEvents, group.currencyCode, ownerMemberId)
        val digits = runCatching { SharedSplitMoney.digits(group.currencyCode) }.getOrDefault(2)

        projection.debtById.values.forEach { debt ->
            val isCreditor = debt.creditorMemberId == actorMemberId
            val isDebtor = debt.debtorMemberId == actorMemberId
            if (!isCreditor && !isDebtor) return@forEach

            val counterpartMemberId = if (isCreditor) debt.debtorMemberId else debt.creditorMemberId
            val friendId = memberToFriend[counterpartMemberId] ?: return@forEach

            val parentEvent = domainEvents.find { (it.action as? SharedLedgerAction.ExpenseAdded)?.debts?.any { d -> d.id == debt.debtUnitId } == true }
            val rawDescription = parentEvent?.description?.trim().orEmpty().ifBlank { "Shared expense" }
            val occurredAtMillis = parentEvent?.occurredAtMillis ?: System.currentTimeMillis()
            val originalAmount = BigDecimal.valueOf(if (isCreditor) debt.originalAmountMinor else -debt.originalAmountMinor, digits).toDouble()
            val remainingAmount = BigDecimal.valueOf(if (isCreditor) debt.remainingAmountMinor else -debt.remainingAmountMinor, digits).toDouble()
            val isSettled = debt.remainingAmountMinor <= 0L

            result.getOrPut(friendId) { mutableListOf() }.add(
                FriendGroupTransaction(
                    debtUnitId = debt.debtUnitId,
                    eventId = parentEvent?.eventId,
                    groupId = group.id,
                    groupName = group.name,
                    currencyCode = group.currencyCode,
                    description = rawDescription,
                    occurredAtMillis = occurredAtMillis,
                    amount = if (isSettled) originalAmount else remainingAmount,
                    originalAmount = originalAmount,
                    remainingAmount = remainingAmount,
                    isSettled = isSettled,
                    remainingAmountMinor = debt.remainingAmountMinor,
                    originalAmountMinor = debt.originalAmountMinor,
                )
            )
        }
    }
    return result
}

/** Owns ledger writes so the UI cannot leave a split and its settlement record half-saved. */
internal class ExpenseRepository(private val database: ExpenseDatabase) {
    private val expenseDao = database.expenses()
    private val friendDao = database.friends()
    private val splitDao = database.splitTransactions()

    fun observeFriendGroupTransactions(actorMemberId: String? = null): Flow<Map<String, List<FriendGroupTransaction>>> =
        combine(
            database.sharedGroups().observeAll(),
            database.sharedGroupMembers().observeAll(),
            database.sharedLedgerEvents().observeAll(),
            database.sharedMemberFriendLinks().observeAll(),
        ) { groups, members, events, links ->
            computeFriendGroupTransactions(groups, members, events, links, actorMemberId)
        }

    suspend fun addExpense(draft: ExpenseDraft) {
        expenseDao.insert(
            Expense(
                id = UUID.randomUUID().toString(),
                category = draft.category,
                amount = draft.amount.toDouble(),
                description = draft.note.ifBlank { draft.category },
                date = System.currentTimeMillis(),
                currencyCode = draft.currencyCode,
            )
        )
    }

    suspend fun deleteExpense(id: String) = expenseDao.delete(id)
}
