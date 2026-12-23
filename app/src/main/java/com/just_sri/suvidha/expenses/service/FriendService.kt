package com.just_sri.suvidha.expenses.service

import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.FriendRepository
import com.just_sri.suvidha.expenses.data.SharedMemberFriendLinkEntity
import com.just_sri.suvidha.expenses.domain.NameLimits
import com.just_sri.suvidha.expenses.engine.ActionRegistry
import com.just_sri.suvidha.expenses.engine.ActionResult
import com.just_sri.suvidha.expenses.engine.ConditionRegistry
import com.just_sri.suvidha.expenses.engine.ExecutionResult
import com.just_sri.suvidha.expenses.engine.Rule
import com.just_sri.suvidha.expenses.engine.RuleEngine
import com.just_sri.suvidha.expenses.engine.ValidationResult
import java.util.UUID
import kotlinx.coroutines.CancellationException

internal data class FriendRuleInput(
    val friendId: String = "",
    val name: String = "",
    val identity: String = "",
    val groupId: String = "",
    val memberId: String = "",
    val actorId: String = "",
) {
    internal var resolvedIdentity: ResolvedFriendIdentity = ResolvedFriendIdentity("")
}

/** All local friend workflows run the exact rules declared in friends.yaml. */
internal class FriendService(
    yamlContent: String,
    private val repository: FriendRepository,
    private val resolver: FriendIdentityResolver,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    private class Rollback(val result: ExecutionResult) : RuntimeException()
    private val conditions: ConditionRegistry<FriendRuleInput> = ConditionRegistry()
    private val actions: ActionRegistry<FriendRuleInput> = ActionRegistry()
    private val engine: RuleEngine<FriendRuleInput> = RuleEngine(conditions, actions, requireActors = true)

    init {
        registerConditions()
        registerActions()
        engine.loadYaml(yamlContent, validateRegistries = true)
    }

    fun getRule(ruleId: String): Rule? = engine.getRule(ruleId)

    suspend fun canExecuteRule(ruleId: String, input: FriendRuleInput, actorId: String): ValidationResult =
        engine.canExecute(ruleId, createContext(ruleId, input, actorId))

    suspend fun executeRule(ruleId: String, input: FriendRuleInput, actorId: String): ExecutionResult {
        val context: FriendRuleInput = createContext(ruleId, input, actorId)
        val result: ExecutionResult = engine.execute(ruleId, context) { execute ->
            if (ruleId == "search_friend") execute() else executeTransaction(execute)
        }
        if (result is ExecutionResult.Success && ruleId == "add_friend") resolver.remember(context.resolvedIdentity)
        return result
    }

    private suspend fun executeTransaction(execute: suspend () -> ExecutionResult): ExecutionResult = try {
        repository.withTransaction {
            execute().also { outcome: ExecutionResult -> if (outcome !is ExecutionResult.Success) throw Rollback(outcome) }
        }
    } catch (rollback: Rollback) {
        rollback.result
    }

    private fun createContext(ruleId: String, input: FriendRuleInput, actorId: String): FriendRuleInput = input.copy(
        name = input.name.trim(), identity = input.identity.trim(), actorId = actorId,
        friendId = if (ruleId == "add_friend") "" else input.friendId,
    )

    private fun registerConditions(): Unit {
        conditions.registerActor("user") { ValidationResult.Allowed }
        conditions.registerPredicate("friend_search_query_valid", FriendIdentityResolver.INVALID_IDENTITY_MESSAGE) { context: FriendRuleInput ->
            resolver.isValid(context.identity)
        }
        conditions.registerPreparation("friend_name_valid") { context: FriendRuleInput ->
            if (context.name.length in 1..NameLimits.PERSON_NAME) ValidationResult.Allowed
            else ValidationResult.Denied("friend_name_valid", "Enter a name with up to ${NameLimits.PERSON_NAME} characters.")
        }
        conditions.registerPredicate("friend_exists", "This friend is no longer available.") { context: FriendRuleInput ->
            repository.findFriend(context.friendId) != null
        }
        conditions.registerPredicate("target_group_member_exists", "Choose a member of this group.") { context: FriendRuleInput ->
            hasTargetMember(context)
        }
        conditions.registerPredicate("member_friend_link_exists", "This friend is no longer linked to that member.") { input: FriendRuleInput ->
            repository.getLinks().any { it.memberId == input.memberId && it.friendId == input.friendId }
        }
        conditions.register("friend_identity_available", ::validateIdentity)
        conditions.registerPreparation("friend_identity_available", ::resolveIdentity)
    }

    private suspend fun hasTargetMember(input: FriendRuleInput): Boolean =
        FriendIdentityResolver.PUBLIC_ID_PATTERN.matches(input.memberId) && repository.hasMember(input.groupId, input.memberId)

    private suspend fun resolveIdentity(input: FriendRuleInput): ValidationResult = try {
        input.resolvedIdentity = when {
            input.memberId.isNotEmpty() -> ResolvedFriendIdentity(input.memberId)
            input.identity.isBlank() -> ResolvedFriendIdentity("")
            else -> resolver.resolve(input.identity)
        }
        ValidationResult.Allowed
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        ValidationResult.Denied("friend_identity_available", failure.message ?: "Could not resolve this identity.")
    }

    private suspend fun validateIdentity(input: FriendRuleInput): ValidationResult {
        // Linking checks membership through target_group_member_exists; adding from a member checks it here.
        if (input.friendId.isEmpty() && (input.memberId.isNotEmpty() || input.groupId.isNotEmpty()) && !hasTargetMember(input)) {
            return ValidationResult.Denied("friend_identity_available", "Choose a member of this group.")
        }
        val identity: ResolvedFriendIdentity = input.resolvedIdentity
        if (identity.publicId.isEmpty()) return ValidationResult.Allowed
        if (identity.publicId == input.actorId) return ValidationResult.Denied("friend_identity_available", "This is your own public ID. Ask your friend for theirs.")
        val links: List<SharedMemberFriendLinkEntity> = repository.getLinks()
        val targetFriendId: String = input.friendId
        if (links.any { it.memberId == identity.publicId && (targetFriendId.isEmpty() || it.friendId != targetFriendId) }) {
            return ValidationResult.Denied("friend_identity_available", "This public ID is already saved as a friend.")
        }
        if (targetFriendId.isNotEmpty() && links.any { it.friendId == targetFriendId && it.memberId != identity.publicId }) {
            return ValidationResult.Denied("friend_identity_available", "This friend is already linked to another public ID. Unlink it first.")
        }
        return ValidationResult.Allowed
    }

    private fun registerActions(): Unit {
        actions.registerValue("resolve_friend_identity") { context: FriendRuleInput -> resolver.resolve(context.identity).publicId }
        actions.register("persist_friend_with_identity") { context: FriendRuleInput ->
            val friend: Friend = Friend(newId(), context.name, nowMillis())
            repository.saveFriend(friend)
            context.resolvedIdentity.publicId.takeIf { it.isNotEmpty() }?.let { key: String ->
                repository.saveLink(SharedMemberFriendLinkEntity(key, friend.id, friend.updatedAt))
            }
            ActionResult.Success(friend.id)
        }
        actions.registerUnit("update_friend_name") { input: FriendRuleInput ->
            val friend: Friend = checkNotNull(repository.findFriend(input.friendId))
            repository.saveFriend(friend.copy(name = input.name, updatedAt = nowMillis()))
        }
        actions.registerUnit("remove_local_friend") { context: FriendRuleInput -> repository.deleteFriend(context.friendId) }
        actions.registerUnit("persist_member_friend_link") { input: FriendRuleInput ->
            repository.saveLink(SharedMemberFriendLinkEntity(input.memberId, input.friendId, nowMillis()))
        }
        actions.registerUnit("delete_member_friend_link") { context: FriendRuleInput -> repository.deleteLink(context.memberId) }
    }
}
