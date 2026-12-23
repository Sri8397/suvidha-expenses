package com.just_sri.suvidha.expenses.domain

/** Monetary values in a shared ledger are stored in the currency's minor unit, never Double. */
data class SharedDebtUnit(
    val id: String,
    val creditorMemberId: String,
    val debtorMemberId: String,
    val amountMinor: Long,
)

data class SharedSettlementAllocation(
    val debtUnitId: String,
    val amountMinor: Long,
)

sealed interface SharedLedgerAction {
    /** With [needsApproval], each debtor must approve their own debt before it counts; older splits count at once. */
    data class ExpenseAdded(
        val currencyCode: String,
        val debts: List<SharedDebtUnit>,
        val needsApproval: Boolean = false,
    ) : SharedLedgerAction

    /** The debtor's answer to a split that waits for approval. Approving makes the debt count; declining voids it. */
    data class DebtAnswered(val debtUnitId: String, val isApproved: Boolean) : SharedLedgerAction

    /** Settles exact debt units, optionally in part. All allocations apply atomically. */
    data class SettlementRecorded(val allocations: List<SharedSettlementAllocation>) : SharedLedgerAction

    /** The debtor says they paid part of a debt. Balances stay as they are until the creditor approves. */
    data class PaymentClaimed(val debtUnitId: String, val amountMinor: Long) : SharedLedgerAction

    /** The creditor's answer to a claim; approving settles the claimed amount. */
    data class PaymentClaimResolved(val claimEventId: String, val isApproved: Boolean) : SharedLedgerAction

    /** Removes one outstanding debt while preserving the causal history. */
    data class DebtRemoved(val debtUnitId: String) : SharedLedgerAction

    data class ChatMessage(val text: String) : SharedLedgerAction

    /** Renames the group for every member; the most recent rename by an admin wins. */
    data class GroupRenamed(val name: String) : SharedLedgerAction
}

/** Local domain event. Authentication and encryption fields are intentionally added with their protocol. */
data class SharedLedgerEvent(
    val eventId: String,
    val groupId: String,
    val actorMemberId: String,
    val parentEventIds: Set<String>,
    val occurredAtMillis: Long,
    val action: SharedLedgerAction,
    val description: String = "",
)

data class SharedDebtBalance(
    val debtUnitId: String,
    val creditorMemberId: String,
    val debtorMemberId: String,
    val originalAmountMinor: Long,
    val remainingAmountMinor: Long,
)

/** A payment the debtor reports and the creditor has not answered yet. */
data class SharedPaymentClaim(
    val eventId: String,
    val debtUnitId: String,
    val debtorMemberId: String,
    val creditorMemberId: String,
    val amountMinor: Long,
)

/** A debt added with approval required that its debtor has not answered yet. It is not part of any balance. */
data class SharedPendingApproval(
    val eventId: String,
    val debtUnitId: String,
    val creditorMemberId: String,
    val debtorMemberId: String,
    val amountMinor: Long,
    val description: String,
)

data class SharedLedgerProjection(
    /** Positive means the member is owed money; negative means the member owes money. */
    val balanceByMemberId: Map<String, Long>,
    val debtById: Map<String, SharedDebtBalance>,
    val acceptedEventIds: Set<String>,
    val pendingEventIds: Set<String>,
    val rejectedEvents: Map<String, String>,
    /** Claims waiting for the creditor. A claim whose debt no longer covers it is not listed. */
    val pendingClaims: List<SharedPaymentClaim> = emptyList(),
    /** Debts waiting for their debtor's approval; kept out of [debtById] and [balanceByMemberId]. */
    val pendingApprovals: List<SharedPendingApproval> = emptyList(),
)

/**
 * Rebuilds one group's balances from immutable events. Causal parents are applied first;
 * concurrent ready events use event ID as a deterministic tie-breaker on every device.
 */
fun projectSharedLedger(
    groupId: String,
    events: Iterable<SharedLedgerEvent>,
    currencyCode: String,
    ownerMemberId: String? = null,
): SharedLedgerProjection {
    val rejected = linkedMapOf<String, String>()
    val byId = linkedMapOf<String, SharedLedgerEvent>()
    val conflicts = mutableSetOf<String>()

    events.forEach { event ->
        if (event.eventId.isBlank() || event.actorMemberId.isBlank()) {
            rejected[event.eventId] = "Event ID and actor member ID are required."
            return@forEach
        }
        if (event.groupId != groupId) {
            rejected[event.eventId] = "Event belongs to a different group."
            return@forEach
        }
        val prior = byId[event.eventId]
        if (prior == null) {
            byId[event.eventId] = event
        } else if (prior != event) {
            conflicts += event.eventId
        }
    }
    conflicts.forEach { id ->
        byId.remove(id)
        rejected[id] = "Conflicting events use the same event ID."
    }

    val pending = byId.values
        .filter { event -> event.parentEventIds.any { it !in byId && it !in rejected } }
        .mapTo(mutableSetOf(), SharedLedgerEvent::eventId)

    // Every descendant of a missing ancestor must wait too, rather than being
    // rejected merely because its immediate parent is also waiting.
    val descendants = mutableMapOf<String, MutableList<String>>()
    byId.values.forEach { event -> event.parentEventIds.forEach { parent -> descendants.getOrPut(parent, ::mutableListOf).add(event.eventId) } }
    val waiting = java.util.ArrayDeque(pending)
    while (waiting.isNotEmpty()) {
        descendants[waiting.removeFirst()].orEmpty().forEach { child -> if (pending.add(child)) waiting.addLast(child) }
    }

    val candidates = byId.values.filterNot { it.eventId in pending }
    val indegree = candidates.associate { event ->
        event.eventId to event.parentEventIds.count { parent -> candidates.any { it.eventId == parent } }
    }.toMutableMap()
    val children = mutableMapOf<String, MutableList<String>>()
    candidates.forEach { event ->
        event.parentEventIds.filter { it in indegree }.forEach { parent ->
            children.getOrPut(parent, ::mutableListOf).add(event.eventId)
        }
    }
    val ready = java.util.PriorityQueue<String>()
    indegree.filterValues { it == 0 }.keys.forEach(ready::add)
    val orderedIds = mutableListOf<String>()
    while (ready.isNotEmpty()) {
        val id = ready.remove()
        orderedIds += id
        children[id].orEmpty().forEach { child ->
            val nextDegree = indegree.getValue(child) - 1
            indegree[child] = nextDegree
            if (nextDegree == 0) ready.add(child)
        }
    }
    val cyclicIds = candidates.map(SharedLedgerEvent::eventId).toSet() - orderedIds.toSet()
    cyclicIds.forEach { rejected[it] = "Event ancestry contains a cycle." }

    val accepted = linkedSetOf<String>()
    val ancestorIds = mutableMapOf<String, Set<String>>()
    val debts = linkedMapOf<String, SharedDebtBalance>()
    val claims = linkedMapOf<String, SharedPaymentClaim>()
    val answeredClaimIds = mutableSetOf<String>()
    val awaiting = linkedMapOf<String, SharedPendingApproval>()
    val voidedDebtIds = mutableSetOf<String>()
    fun isTaken(debtId: String): Boolean = debtId in debts || debtId in awaiting || debtId in voidedDebtIds
    fun isCreatedIn(debtId: String, ancestors: Set<String>): Boolean = ancestors.any { parentId ->
        (byId[parentId]?.action as? SharedLedgerAction.ExpenseAdded)?.debts?.any { it.id == debtId } == true
    }

    orderedIds.forEach { id ->
        val event = byId.getValue(id)
        val invalidParent = event.parentEventIds.firstOrNull { it !in accepted }
        if (invalidParent != null) {
            rejected[id] = "Required parent event '$invalidParent' was not accepted."
            return@forEach
        }
        val ancestors = event.parentEventIds + event.parentEventIds.flatMap { ancestorIds[it].orEmpty() }

        when (val action = event.action) {
            is SharedLedgerAction.ExpenseAdded -> {
                // Legacy: older builds cancelled a split by editing its stored description. New
                // cancellations relay DebtRemoved events instead and never rewrite an event.
                if (event.description.contains("(Cancelled)", ignoreCase = true)) {
                    accepted += id
                    ancestorIds[id] = ancestors
                    return@forEach
                }
                val duplicateDebtIds = action.debts.groupBy(SharedDebtUnit::id).filterValues { it.size > 1 }.keys
                val invalidDebt = action.debts.firstOrNull { debt ->
                    debt.id.isBlank() || debt.creditorMemberId.isBlank() || debt.debtorMemberId.isBlank() ||
                        debt.creditorMemberId != event.actorMemberId || debt.creditorMemberId == debt.debtorMemberId || debt.amountMinor <= 0 ||
                        isTaken(debt.id) || debt.id in duplicateDebtIds
                }
                if (currencyCode.isBlank() || action.currencyCode != currencyCode || invalidDebt != null) {
                    rejected[id] = if (invalidDebt != null) {
                        "Expense contains an invalid or duplicate debt unit."
                    } else if (action.currencyCode != currencyCode) {
                        "Expense currency does not match the group's currency."
                    } else {
                        "Group currency code is required."
                    }
                    return@forEach
                }
                action.debts.forEach { debt ->
                    if (action.needsApproval) {
                        awaiting[debt.id] = SharedPendingApproval(id, debt.id, debt.creditorMemberId, debt.debtorMemberId, debt.amountMinor, event.description)
                    } else {
                        debts[debt.id] = SharedDebtBalance(debt.id, debt.creditorMemberId, debt.debtorMemberId, debt.amountMinor, debt.amountMinor)
                    }
                }
            }

            is SharedLedgerAction.DebtAnswered -> {
                val waiting = awaiting[action.debtUnitId]
                if (waiting == null || event.actorMemberId != waiting.debtorMemberId || !isCreatedIn(waiting.debtUnitId, ancestors)) {
                    rejected[id] = "Only the person who owes it can answer a split that waits for approval."
                    return@forEach
                }
                awaiting.remove(waiting.debtUnitId)
                if (action.isApproved) {
                    debts[waiting.debtUnitId] = SharedDebtBalance(waiting.debtUnitId, waiting.creditorMemberId, waiting.debtorMemberId, waiting.amountMinor, waiting.amountMinor)
                } else {
                    voidedDebtIds += waiting.debtUnitId
                }
            }

            is SharedLedgerAction.SettlementRecorded -> {
                val allocationsByDebt = action.allocations.groupBy(SharedSettlementAllocation::debtUnitId)
                val invalidAllocation = action.allocations.firstOrNull { allocation ->
                    allocation.debtUnitId.isBlank() || allocation.amountMinor <= 0 ||
                        allocationsByDebt[allocation.debtUnitId]?.size != 1
                }
                val unavailableDebt = action.allocations.firstOrNull { allocation ->
                    val debt = debts[allocation.debtUnitId]
                    val isAuthorized = debt != null && (
                        event.actorMemberId in setOf(debt.creditorMemberId, debt.debtorMemberId) ||
                        (ownerMemberId != null && event.actorMemberId == ownerMemberId)
                    )
                    debt == null || !isAuthorized || debt.remainingAmountMinor < allocation.amountMinor ||
                        debt.debtUnitId.let { debtId ->
                            val creator = orderedIds.firstOrNull { parentId ->
                                (byId[parentId]?.action as? SharedLedgerAction.ExpenseAdded)
                                    ?.debts?.any { it.id == debtId } == true
                            }
                            creator == null || creator !in ancestors
                        }
                }
                if (action.allocations.isEmpty() || invalidAllocation != null || unavailableDebt != null) {
                    rejected[id] = when {
                        action.allocations.isEmpty() -> "Settlement must allocate at least one debt unit."
                        invalidAllocation != null -> "Settlement contains an invalid or duplicate allocation."
                        else -> "Settlement references an unavailable, non-causal, or over-allocated debt unit."
                    }
                    return@forEach
                }
                action.allocations.forEach { allocation ->
                    val debt = debts.getValue(allocation.debtUnitId)
                    debts[allocation.debtUnitId] = debt.copy(
                        remainingAmountMinor = debt.remainingAmountMinor - allocation.amountMinor,
                    )
                }
            }
            is SharedLedgerAction.PaymentClaimed -> {
                val debt = debts[action.debtUnitId]
                if (debt == null || event.actorMemberId != debt.debtorMemberId || action.amountMinor !in 1..debt.remainingAmountMinor || !isCreatedIn(debt.debtUnitId, ancestors)) {
                    rejected[id] = "Only the debtor can claim a payment within an outstanding, causal debt."
                    return@forEach
                }
                claims[id] = SharedPaymentClaim(id, debt.debtUnitId, debt.debtorMemberId, debt.creditorMemberId, action.amountMinor)
            }
            is SharedLedgerAction.PaymentClaimResolved -> {
                val claim = claims[action.claimEventId]
                val debt = claim?.let { debts[it.debtUnitId] }
                if (claim == null || debt == null || action.claimEventId !in ancestors || action.claimEventId in answeredClaimIds ||
                    event.actorMemberId != claim.creditorMemberId || (action.isApproved && claim.amountMinor > debt.remainingAmountMinor)) {
                    rejected[id] = "Only the creditor can answer an open claim the debt still covers."
                    return@forEach
                }
                answeredClaimIds += action.claimEventId
                if (action.isApproved) debts[debt.debtUnitId] = debt.copy(remainingAmountMinor = debt.remainingAmountMinor - claim.amountMinor)
            }
            is SharedLedgerAction.DebtRemoved -> {
                val debt = debts[action.debtUnitId]
                val waiting = awaiting[action.debtUnitId]
                val creditorId = debt?.creditorMemberId ?: waiting?.creditorMemberId
                val creator = orderedIds.firstOrNull { parentId ->
                    (byId[parentId]?.action as? SharedLedgerAction.ExpenseAdded)
                        ?.debts?.any { it.id == action.debtUnitId } == true
                }
                // Keep accepting historical owner removals so upgrading does not invalidate
                // existing ledger history; new UI actions are limited to the expense author.
                if (creditorId == null || (event.actorMemberId != creditorId && event.actorMemberId != ownerMemberId) ||
                    (debt != null && debt.remainingAmountMinor <= 0) || creator !in ancestors) {
                    rejected[id] = "Only the expense author or group owner can remove an outstanding, causal debt."
                    return@forEach
                }
                if (debt != null) debts[action.debtUnitId] = debt.copy(remainingAmountMinor = 0)
                else if (waiting != null) { awaiting.remove(waiting.debtUnitId); voidedDebtIds += waiting.debtUnitId }
            }
            is SharedLedgerAction.ChatMessage -> {
                if (action.text.isBlank()) {
                    rejected[id] = "Chat message text cannot be blank."
                    return@forEach
                }
            }
            is SharedLedgerAction.GroupRenamed -> {
                if (action.name.isBlank()) {
                    rejected[id] = "Group name cannot be blank."
                    return@forEach
                }
            }
        }
        accepted += id
        ancestorIds[id] = ancestors
    }

    val balances = mutableMapOf<String, Long>()
    debts.values.forEach { debt ->
        if (debt.remainingAmountMinor > 0) {
            balances[debt.creditorMemberId] = Math.addExact(
                balances[debt.creditorMemberId] ?: 0L,
                debt.remainingAmountMinor,
            )
            balances[debt.debtorMemberId] = Math.subtractExact(
                balances[debt.debtorMemberId] ?: 0L,
                debt.remainingAmountMinor,
            )
        }
    }

    return SharedLedgerProjection(
        balanceByMemberId = balances.filterValues { it != 0L },
        debtById = debts,
        acceptedEventIds = accepted,
        pendingEventIds = pending,
        rejectedEvents = rejected,
        pendingClaims = claims.values.filter { it.eventId !in answeredClaimIds && it.amountMinor <= (debts[it.debtUnitId]?.remainingAmountMinor ?: 0L) },
        pendingApprovals = awaiting.values.toList(),
    )
}
