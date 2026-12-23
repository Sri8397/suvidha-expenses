package com.just_sri.suvidha.expenses.service

import com.just_sri.suvidha.expenses.data.DirectChatRepository
import com.just_sri.suvidha.expenses.data.DirectMessageAction
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import com.just_sri.suvidha.expenses.data.DirectSyncState
import com.just_sri.suvidha.expenses.domain.DirectChatEntry
import com.just_sri.suvidha.expenses.domain.DirectChatProjection
import com.just_sri.suvidha.expenses.domain.DirectChatWire
import com.just_sri.suvidha.expenses.domain.DirectDelivery
import com.just_sri.suvidha.expenses.domain.MAX_SETTLEMENT_MINOR
import com.just_sri.suvidha.expenses.engine.ActionRegistry
import com.just_sri.suvidha.expenses.engine.ConditionRegistry
import com.just_sri.suvidha.expenses.engine.ExecutionResult
import com.just_sri.suvidha.expenses.engine.Rule
import com.just_sri.suvidha.expenses.engine.RuleEngine
import com.just_sri.suvidha.expenses.engine.ValidationResult
import java.util.UUID

/** For a message, [text] is the message body; for a split it is the title. [messageId] names an existing entry to retry. */
internal data class DirectChatRuleInput(
    val friendId: String = "",
    val text: String = "",
    val amountMinor: Long = 0L,
    val currencyCode: String = "",
    val isPaidBySelf: Boolean = true,
    val messageId: String = "",
    val isApproved: Boolean = false,
    val shareMinor: Long? = null,
)

/** Local 1-to-1 chat writes run the rules in direct_chat.yaml; delivery happens later through sync. */
internal class DirectChatService(
    yamlContent: String,
    private val repository: DirectChatRepository,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    private class Rollback(val result: ExecutionResult) : RuntimeException()
    private val conditions: ConditionRegistry<DirectChatRuleInput> = ConditionRegistry()
    private val actions: ActionRegistry<DirectChatRuleInput> = ActionRegistry()
    private val engine: RuleEngine<DirectChatRuleInput> = RuleEngine(conditions, actions, requireActors = true)

    init {
        registerConditions()
        registerActions()
        engine.loadYaml(yamlContent, validateRegistries = true)
    }

    fun getRule(ruleId: String): Rule? = engine.getRule(ruleId)

    suspend fun canExecuteRule(ruleId: String, input: DirectChatRuleInput): ValidationResult = engine.canExecute(ruleId, input)

    suspend fun executeRule(ruleId: String, input: DirectChatRuleInput): ExecutionResult =
        engine.execute(ruleId, input) { execute -> executeTransaction(execute) }

    private suspend fun executeTransaction(execute: suspend () -> ExecutionResult): ExecutionResult = try {
        repository.withTransaction {
            execute().also { outcome: ExecutionResult -> if (outcome !is ExecutionResult.Success) throw Rollback(outcome) }
        }
    } catch (rollback: Rollback) {
        rollback.result
    }

    private fun registerConditions(): Unit {
        conditions.registerActor("user") { ValidationResult.Allowed }
        conditions.registerPredicate("friend_exists", "This friend is no longer available.") { input: DirectChatRuleInput ->
            repository.findFriend(input.friendId) != null
        }
        conditions.registerPredicate("friend_has_public_id", "Add this friend's public ID to chat with them.") { input: DirectChatRuleInput ->
            repository.findPublicId(input.friendId) != null
        }
        conditions.registerPredicate("direct_message_valid", "Enter a message up to ${DirectChatWire.MAX_MESSAGE_LENGTH} characters.") { input: DirectChatRuleInput ->
            DirectChatWire.isValidMessage(input.text)
        }
        conditions.registerPredicate("direct_split_valid", "Enter a title and an amount to split.") { input: DirectChatRuleInput ->
            DirectChatWire.isValidTitle(input.text) && DirectChatWire.isValidAmount(input.amountMinor) && DirectChatWire.isValidCurrency(input.currencyCode) &&
                (input.shareMinor == null || input.shareMinor in 1..input.amountMinor)
        }
        conditions.registerPredicate("direct_settlement_valid", "Enter an amount to report as paid.") { input: DirectChatRuleInput ->
            DirectChatWire.isValidTitle(input.text) && input.amountMinor in 1..MAX_SETTLEMENT_MINOR && DirectChatWire.isValidCurrency(input.currencyCode)
        }
        conditions.registerPredicate("direct_settlement_answerable", "Only the other person can answer something that is still waiting for approval.") { input: DirectChatRuleInput ->
            currentEntry(input)?.let(DirectChatProjection::canAnswer) == true
        }
        conditions.registerPredicate("direct_message_editable", "You can edit your own text messages for 24 hours, and only to change the text.") { input: DirectChatRuleInput ->
            currentEntry(input)?.let { entry -> DirectChatProjection.canEdit(entry, nowMillis()) && entry.text != input.text.trim() } == true
        }
        conditions.registerPredicate("direct_message_deletable", "You can only delete your own messages.") { input: DirectChatRuleInput ->
            currentEntry(input)?.let(DirectChatProjection::canDelete) == true
        }
        conditions.registerPredicate("direct_message_failed", "This message is not waiting to be retried.") { input: DirectChatRuleInput ->
            repository.findMessage(input.messageId).let { DirectDelivery.canRetry(it) && it?.friendId == input.friendId }
        }
    }

    private fun registerActions(): Unit {
        actions.registerUnit("persist_direct_message") { input: DirectChatRuleInput ->
            repository.saveMessage(outgoing(input, DirectMessageKind.MESSAGE))
        }
        actions.registerUnit("persist_direct_split") { input: DirectChatRuleInput ->
            repository.saveMessage(outgoing(input, DirectMessageKind.SPLIT_REQUEST))
        }
        actions.registerUnit("persist_direct_settlement") { input: DirectChatRuleInput ->
            repository.saveMessage(outgoing(input, DirectMessageKind.SETTLEMENT))
        }
        actions.registerUnit("persist_direct_answer") { input: DirectChatRuleInput ->
            repository.saveMessage(change(input, if (input.isApproved) DirectMessageAction.APPROVE else DirectMessageAction.DECLINE))
        }
        actions.registerUnit("mark_direct_messages_seen") { input: DirectChatRuleInput ->
            repository.markSeen(input.friendId)
        }
        actions.registerUnit("persist_direct_edit") { input: DirectChatRuleInput ->
            if (!repository.updateUnsentText(input.messageId, input.text.trim())) repository.saveMessage(change(input, DirectMessageAction.EDIT))
        }
        actions.registerUnit("persist_direct_delete") { input: DirectChatRuleInput ->
            if (!repository.deleteUnsent(input.messageId)) repository.saveMessage(change(input, DirectMessageAction.DELETE))
        }
        // Keeps the stored gift wrap so the friend can never receive the same message twice.
        actions.registerUnit("requeue_direct_message") { input: DirectChatRuleInput ->
            val message: DirectMessageEntity? = repository.findMessage(input.messageId)
            repository.markDelivery(input.messageId, DirectSyncState.PENDING, message?.wrapEventJson)
        }
    }

    /** The message as currently shown, for the friend in [input]; null when it does not exist or belongs to someone else. */
    private suspend fun currentEntry(input: DirectChatRuleInput): DirectChatEntry? {
        val original: DirectMessageEntity = repository.findMessage(input.messageId)?.takeIf { it.friendId == input.friendId && !it.isChange } ?: return null
        val changes: List<DirectMessageEntity> = original.rumorId?.let { repository.findChanges(it) }.orEmpty()
        return DirectChatProjection.entries(listOf(original) + changes).singleOrNull()
    }

    /** A new edit or delete row pointing at the original's rumor ID; only built once the original has been wrapped. */
    private suspend fun change(input: DirectChatRuleInput, action: String): DirectMessageEntity {
        val original: DirectMessageEntity = repository.findMessage(input.messageId) ?: error("This message is no longer available.")
        val referenceRumorId: String = original.rumorId ?: error("This message is no longer available.")
        val text: String = if (action == DirectMessageAction.EDIT) input.text.trim() else ""
        return outgoing(input, original.kind).copy(text = text, action = action, referenceRumorId = referenceRumorId)
    }

    private fun outgoing(input: DirectChatRuleInput, kind: String): DirectMessageEntity = DirectMessageEntity(
        id = newId(), friendId = input.friendId, isOutgoing = true, kind = kind, text = input.text.trim(),
        amountMinor = input.amountMinor, currencyCode = input.currencyCode, isPaidBySender = input.isPaidBySelf,
        createdAtMillis = nowMillis(), syncState = DirectSyncState.PENDING, shareMinor = input.shareMinor,
    )
}
