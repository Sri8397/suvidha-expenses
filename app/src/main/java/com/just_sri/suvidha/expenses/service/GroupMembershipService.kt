package com.just_sri.suvidha.expenses.service

import android.content.Context
import android.util.Log
import com.just_sri.suvidha.expenses.data.ExpenseDatabase
import com.just_sri.suvidha.expenses.data.SharedGroupMemberEntity
import com.just_sri.suvidha.expenses.data.SharedGroupRepository
import com.just_sri.suvidha.expenses.domain.SharedLedgerAction
import com.just_sri.suvidha.expenses.domain.SharedLedgerCodec
import com.just_sri.suvidha.expenses.engine.ActionRegistry
import com.just_sri.suvidha.expenses.engine.ActionResult
import com.just_sri.suvidha.expenses.engine.ConditionRegistry
import com.just_sri.suvidha.expenses.engine.ExecutionResult
import com.just_sri.suvidha.expenses.engine.Rule
import com.just_sri.suvidha.expenses.engine.RuleEngine
import com.just_sri.suvidha.expenses.engine.ValidationResult
import com.just_sri.suvidha.expenses.sync.PeerSplitRelaySync
import com.just_sri.suvidha.expenses.sync.PeerSplitService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Runs every group workflow declared in group_membership.yaml. Actors and conditions here are
 * the single place permissions are checked; the PeerSplitService calls only do protocol work.
 */
internal class GroupMembershipService(
    yamlContent: String,
    private val database: ExpenseDatabase,
    private val repository: SharedGroupRepository,
    private val peers: PeerSplitService,
    private val relay: PeerSplitRelaySync,
) {
    constructor(
        context: Context,
        database: ExpenseDatabase,
        repository: SharedGroupRepository,
        peers: PeerSplitService,
        relay: PeerSplitRelaySync,
    ) : this(
        yamlContent = readRulesYaml(context),
        database = database,
        repository = repository,
        peers = peers,
        relay = relay,
    )

    val conditionRegistry: ConditionRegistry<GroupRuleInput> = ConditionRegistry()
    val actionRegistry: ActionRegistry<GroupRuleInput> = ActionRegistry()
    val engine: RuleEngine<GroupRuleInput> = RuleEngine(conditionRegistry, actionRegistry, requireActors = true)

    init {
        registerActors()
        registerConditions()
        registerActions()
        engine.loadYaml(yamlContent, validateRegistries = true)
    }

    suspend fun executeRule(ruleId: String, context: GroupRuleInput): ExecutionResult {
        return engine.execute(ruleId, context)
    }

    suspend fun canExecuteRule(ruleId: String, context: GroupRuleInput): ValidationResult {
        return engine.canExecute(ruleId, context)
    }

    fun getRule(ruleId: String): Rule? {
        return engine.getRule(ruleId)
    }

    private suspend fun activeMembers(groupId: String): List<SharedGroupMemberEntity> =
        database.sharedGroupMembers().getByGroup(groupId).filter { it.isActive }

    private fun registerActors(): Unit {
        conditionRegistry.registerActor("active_member") { context: GroupRuleInput ->
            val isActive: Boolean = activeMembers(context.groupId).any { it.memberId == context.actorMemberId }
            if (isActive) ValidationResult.Allowed else ValidationResult.Denied("active_member", "Only an active group member can do this.")
        }
        conditionRegistry.registerActor("owner_only") { context: GroupRuleInput ->
            val isOwner: Boolean = activeMembers(context.groupId).any { it.memberId == context.actorMemberId && it.role == "owner" }
            if (isOwner) ValidationResult.Allowed else ValidationResult.Denied("owner_only", "Only the group owner can do this.")
        }
        conditionRegistry.registerActor("user") { ValidationResult.Allowed }
    }

    private fun registerConditions(): Unit {
        conditionRegistry.register("owner_must_transfer_or_close") { context: GroupRuleInput ->
            val members: List<SharedGroupMemberEntity> = activeMembers(context.groupId)
            val isOwner: Boolean = members.any { it.memberId == context.actorMemberId && it.role == "owner" }
            if (isOwner && members.any { it.memberId != context.actorMemberId }) {
                ValidationResult.Denied("owner_must_transfer_or_close", "Transfer group ownership or close the group before leaving.")
            } else {
                ValidationResult.Allowed
            }
        }
        conditionRegistry.register("own_balance_settled") { context: GroupRuleInput ->
            val hasOpenBalance: Boolean = repository.replayGroup(context.groupId).debtById.values.any { debt ->
                (debt.debtorMemberId == context.actorMemberId || debt.creditorMemberId == context.actorMemberId) && debt.remainingAmountMinor > 0L
            }
            if (!hasOpenBalance) ValidationResult.Allowed
            else ValidationResult.Denied("own_balance_settled", "Settle your balance in this group before leaving.")
        }
        conditionRegistry.register("target_is_other_active_member") { context: GroupRuleInput ->
            val targetId: String = context.targetMemberId.orEmpty()
            val isOtherActive: Boolean = targetId != context.actorMemberId && activeMembers(context.groupId).any { it.memberId == targetId }
            if (isOtherActive) ValidationResult.Allowed else ValidationResult.Denied("target_is_other_active_member", "Choose another active member of this group.")
        }
        conditionRegistry.register("no_outstanding_pairwise_debts") { context: GroupRuleInput ->
            val targetId: String = context.targetMemberId ?: context.actorMemberId
            val hasDebts: Boolean = repository.replayGroup(context.groupId).debtById.values.any { debt ->
                (debt.debtorMemberId == targetId || debt.creditorMemberId == targetId) && debt.remainingAmountMinor > 0L
            }
            if (!hasDebts) ValidationResult.Allowed else ValidationResult.Denied("no_outstanding_pairwise_debts", "Settle this member's balance before removing them.")
        }
        conditionRegistry.register("no_open_transactions") { context: GroupRuleInput ->
            val hasOpen: Boolean = repository.replayGroup(context.groupId).debtById.values.any { it.remainingAmountMinor > 0L }
            if (hasOpen) ValidationResult.Denied("no_open_transactions", "Settle or delete all open transactions before closing the group.") else ValidationResult.Allowed
        }
        conditionRegistry.register("group_name_valid") { context: GroupRuleInput ->
            val length: Int = context.note.orEmpty().trim().length
            if (length in 1..SharedLedgerCodec.MAX_GROUP_NAME_LENGTH) ValidationResult.Allowed
            else ValidationResult.Denied("group_name_valid", "Enter a group name with up to ${SharedLedgerCodec.MAX_GROUP_NAME_LENGTH} characters.")
        }
        conditionRegistry.register("recipient_is_friend") { context: GroupRuleInput ->
            val targetId: String = context.targetMemberId.orEmpty()
            val isFriend: Boolean = database.sharedMemberFriendLinks().getAll().any { it.memberId == targetId }
            if (isFriend) ValidationResult.Allowed else ValidationResult.Denied("recipient_is_friend", "Only friends can be invited.")
        }
        conditionRegistry.register("recipient_has_nostr_id") { context: GroupRuleInput ->
            val hasNostrKey: Boolean = context.targetMemberId.orEmpty().matches(NOSTR_KEY)
            if (hasNostrKey) ValidationResult.Allowed else ValidationResult.Denied("recipient_has_nostr_id", "Choose a friend with a valid public ID.")
        }
        conditionRegistry.register("recipient_not_member") { context: GroupRuleInput ->
            val isMember: Boolean = activeMembers(context.groupId).any { it.memberId == context.targetMemberId }
            if (!isMember) ValidationResult.Allowed else ValidationResult.Denied("recipient_not_member", "This friend is already a member.")
        }
        conditionRegistry.register("recipient_has_valid_keypackage") { context: GroupRuleInput ->
            val isAvailable: Boolean = peers.checkInvitationAvailable(context.targetMemberId.orEmpty())
            if (isAvailable) ValidationResult.Allowed
            else ValidationResult.Denied("recipient_has_valid_keypackage", "No invite key found. Ask this friend to enable group invitations in Profile, then retry.")
        }
        conditionRegistry.register("actor_is_split_author") { context: GroupRuleInput ->
            val record = database.sharedLedgerEvents().findById(context.eventId)
            val isAuthor: Boolean = record != null && record.groupId == context.groupId &&
                record.actionType == "expense_added" && record.actorMemberId == context.actorMemberId
            if (isAuthor) ValidationResult.Allowed else ValidationResult.Denied("actor_is_split_author", "Only the member who created this split can cancel it.")
        }
        conditionRegistry.register("split_has_outstanding_debts") { context: GroupRuleInput ->
            val hasOutstanding: Boolean = outstandingSplitDebtIds(context).isNotEmpty()
            if (hasOutstanding) ValidationResult.Allowed else ValidationResult.Denied("split_has_outstanding_debts", "This split has nothing left to cancel.")
        }
        conditionRegistry.register("actor_is_outstanding_debt_creditor") { context: GroupRuleInput ->
            val debt = repository.replayGroup(context.groupId).debtById[context.debtUnitId]
            val isCreditor: Boolean = debt != null && debt.creditorMemberId == context.actorMemberId && debt.remainingAmountMinor > 0L
            if (isCreditor) ValidationResult.Allowed else ValidationResult.Denied("actor_is_outstanding_debt_creditor", "Only the person who added the split can delete an outstanding debt.")
        }
        conditionRegistry.register("actor_is_outstanding_debt_debtor") { context: GroupRuleInput ->
            val debt = repository.replayGroup(context.groupId).debtById[context.debtUnitId]
            val isDebtor: Boolean = debt != null && debt.debtorMemberId == context.actorMemberId && debt.remainingAmountMinor > 0L
            if (isDebtor) ValidationResult.Allowed else ValidationResult.Denied("actor_is_outstanding_debt_debtor", "Only the person who owes this can report a payment.")
        }
        conditionRegistry.register("actor_is_pending_debt_debtor") { context: GroupRuleInput ->
            val isDebtor: Boolean = repository.replayGroup(context.groupId).pendingApprovals.any { it.debtUnitId == context.debtUnitId && it.debtorMemberId == context.actorMemberId }
            if (isDebtor) ValidationResult.Allowed else ValidationResult.Denied("actor_is_pending_debt_debtor", "Only the person who owes this can approve or decline it.")
        }
        conditionRegistry.register("actor_is_claim_creditor") { context: GroupRuleInput ->
            val isCreditor: Boolean = repository.replayGroup(context.groupId).pendingClaims.any { it.eventId == context.eventId && it.creditorMemberId == context.actorMemberId }
            if (isCreditor) ValidationResult.Allowed else ValidationResult.Denied("actor_is_claim_creditor", "Only the person who is owed can answer this payment.")
        }
        conditionRegistry.register("message_text_valid") { context: GroupRuleInput ->
            val text: String = context.note.orEmpty()
            when {
                text.isBlank() -> ValidationResult.Denied("message_text_valid", "Message cannot be blank.")
                text.length > SharedLedgerCodec.MAX_CHAT_LENGTH -> ValidationResult.Denied("message_text_valid", "Message is too long (max ${SharedLedgerCodec.MAX_CHAT_LENGTH} characters).")
                else -> ValidationResult.Allowed
            }
        }
        conditionRegistry.register("group_has_other_active_member") { context: GroupRuleInput ->
            val hasOtherMember: Boolean = activeMembers(context.groupId).any { it.memberId != context.actorMemberId }
            if (hasOtherMember) ValidationResult.Allowed
            else ValidationResult.Denied("group_has_other_active_member", "Add a member to this group before splitting an expense.")
        }
        conditionRegistry.register("split_participants_are_active_members") { context: GroupRuleInput ->
            val participantIds: Set<String> = context.splitDraft?.amountsMinorByMemberId?.keys.orEmpty()
            val active: Set<String> = activeMembers(context.groupId).map { it.memberId }.toSet()
            if (participantIds.isNotEmpty() && active.containsAll(participantIds)) ValidationResult.Allowed
            else ValidationResult.Denied("split_participants_are_active_members", "Select active group members.")
        }
        conditionRegistry.register("payment_amount_within_balance") { context: GroupRuleInput ->
            val remaining: Long = repository.replayGroup(context.groupId).debtById[context.debtUnitId]?.remainingAmountMinor ?: 0L
            val amount: Long = context.amountMinor
            if (amount in 1..remaining) ValidationResult.Allowed
            else ValidationResult.Denied("payment_amount_within_balance", "Enter an amount within the outstanding balance.")
        }
        conditionRegistry.register("has_nostr_identity") {
            if (peers.publicId().matches(NOSTR_KEY)) ValidationResult.Allowed
            else ValidationResult.Denied("has_nostr_identity", "A Nostr identity is required.")
        }
    }

    private fun registerActions(): Unit {
        actionRegistry.register("request_mls_self_removal") { context: GroupRuleInput ->
            reconcilingOnFailure(context.groupId, "MLS self-removal failed") { peers.leaveGroup(context.groupId) }
        }
        // The self-remove is only a request until the group admin commits it; report the leave as failed until the roster agrees.
        actionRegistry.register("confirm_self_removal") { context: GroupRuleInput ->
            peers.reconcileRoster(context.groupId)
            val isStillMember: Boolean = activeMembers(context.groupId).any { it.memberId == context.actorMemberId }
            if (isStillMember) ActionResult.Failure("Your removal is waiting for the group admin to confirm. You are still a member until then.")
            else ActionResult.Success()
        }
        actionRegistry.register("mls_remove_member") { context: GroupRuleInput ->
            reconcilingOnFailure(context.groupId, "MLS removal failed") { peers.removeMember(context.groupId, context.targetMemberId.orEmpty()) }
        }
        actionRegistry.register("mls_set_group_admins") { context: GroupRuleInput ->
            reconcilingOnFailure(context.groupId, "Ownership transfer failed") { peers.transferOwnership(context.groupId, context.targetMemberId.orEmpty()) }
        }
        actionRegistry.register("mls_remove_all_members") { context: GroupRuleInput ->
            reconcilingOnFailure(context.groupId, "Closing the group failed") { peers.removeAllOtherMembers(context.groupId) }
        }
        actionRegistry.registerValue("mls_add_member") { context: GroupRuleInput ->
            peers.invite(context.groupId, context.targetMemberId.orEmpty())
        }
        actionRegistry.registerValue("create_mls_group") { context: GroupRuleInput ->
            peers.createGroup(context.note.orEmpty(), context.currencyCode)
        }
        actionRegistry.registerUnit("publish_chat_message") { context: GroupRuleInput ->
            peers.sendChatMessage(context.groupId, context.note.orEmpty())
        }
        actionRegistry.registerUnit("publish_split_expense") { context: GroupRuleInput ->
            peers.addExpense(context.groupId, checkNotNull(context.splitDraft))
        }
        actionRegistry.registerUnit("publish_settlement") { context: GroupRuleInput ->
            peers.settle(context.groupId, context.debtUnitId, context.amountMinor)
        }
        actionRegistry.registerUnit("publish_payment_claim") { context: GroupRuleInput ->
            peers.claimPayment(context.groupId, context.debtUnitId, context.amountMinor)
        }
        actionRegistry.registerUnit("publish_claim_resolution") { context: GroupRuleInput ->
            peers.resolvePaymentClaim(context.groupId, context.eventId, context.isApproved)
        }
        actionRegistry.registerUnit("publish_split_answer") { context: GroupRuleInput ->
            peers.answerSplit(context.groupId, context.debtUnitId, context.isApproved)
        }
        actionRegistry.registerUnit("publish_group_rename") { context: GroupRuleInput ->
            peers.renameGroup(context.groupId, context.note.orEmpty())
        }
        actionRegistry.registerUnit("publish_debt_removal") { context: GroupRuleInput ->
            peers.removeDebt(context.groupId, context.debtUnitId)
        }
        // Each outstanding debt gets a relayed DebtRemoved event; the split shows CANCELLED once none remain.
        actionRegistry.registerUnit("publish_split_debt_removals") { context: GroupRuleInput ->
            outstandingSplitDebtIds(context).forEach { debtUnitId: String -> peers.removeDebt(context.groupId, debtUnitId) }
        }
        actionRegistry.registerUnit("sync_causal_ledger_event") {
            withContext(Dispatchers.IO) { peers.syncIfIdle() }
        }
        // One MarmotManager session generates, publishes (kind 30443) and confirms the key package.
        actionRegistry.registerValue("generate_fresh_mls_keypackage") {
            peers.publishInviteKey()
        }
        // PeerSplitService.sync() fetches pending welcomes, joins invited groups and retries queued invitations.
        actionRegistry.registerUnit("sync_pending_welcomes") {
            withContext(Dispatchers.IO) { peers.sync() }
        }
    }

    /** Runs an MLS roster change and re-reads the roster either way, so Room never lags the MLS state. */
    private suspend fun reconcilingOnFailure(groupId: String, failurePrefix: String, change: suspend () -> Unit): ActionResult {
        return try {
            change()
            peers.reconcileRoster(groupId)
            ActionResult.Success()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Exception) {
            try {
                peers.reconcileRoster(groupId)
            } catch (recoveryFailure: Exception) {
                Log.w("GroupMembershipService", "Roster reconciliation after a failed change failed", recoveryFailure)
            }
            ActionResult.Failure("$failurePrefix: ${failure.message}", failure)
        }
    }

    private suspend fun outstandingSplitDebtIds(context: GroupRuleInput): List<String> {
        val record = database.sharedLedgerEvents().findById(context.eventId) ?: return emptyList()
        val expense = runCatching { SharedLedgerCodec.toDomainEvent(record).action }.getOrNull() as? SharedLedgerAction.ExpenseAdded ?: return emptyList()
        val projection = repository.replayGroup(context.groupId)
        val waiting: Set<String> = projection.pendingApprovals.mapTo(mutableSetOf()) { it.debtUnitId }
        return expense.debts.map { it.id }.filter { it in waiting || (projection.debtById[it]?.remainingAmountMinor ?: 0L) > 0L }
    }

    companion object {
        private val NOSTR_KEY: Regex = Regex("[0-9a-f]{64}")

        fun readRulesYaml(context: Context): String {
            return context.assets.open("group_membership.yaml").bufferedReader().use { it.readText() }
        }
    }
}
