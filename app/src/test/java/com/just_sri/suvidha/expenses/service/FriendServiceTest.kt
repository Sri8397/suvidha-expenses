package com.just_sri.suvidha.expenses.service

import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.FriendRepository
import com.just_sri.suvidha.expenses.data.SharedMemberFriendLinkEntity
import com.just_sri.suvidha.expenses.domain.InviteLink
import com.just_sri.suvidha.expenses.engine.ExecutionResult
import com.just_sri.suvidha.expenses.engine.ValidationResult
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class FriendServiceTest {
    private val ownId: String = "a".repeat(64)
    private val peerId: String = "b".repeat(64)
    private val otherId: String = "c".repeat(64)
    private val repository: FakeFriendRepository = FakeFriendRepository()
    private val pins: MutableMap<String, String> = mutableMapOf()
    private var lookupCount: Int = 0
    private var lookupFailure: Exception? = null
    private val resolver: FriendIdentityResolver = FriendIdentityResolver(
        resolveUsername = { assertFalse(repository.isInTransaction); lookupCount++; lookupFailure?.let { throw it }; peerId },
        resolveAddress = { assertFalse(repository.isInTransaction); lookupCount++; lookupFailure?.let { throw it }; peerId },
        pinUsername = { username: String, key: String -> pins[username] = key },
    )
    private var nextId: Int = 0
    private val service: FriendService = FriendService(readYaml(), repository, resolver, { 42L }, { "friend-${nextId++}" })

    @Test
    fun loadsAllSixRulesAndFailsClosedForUnregisteredNames() {
        val expectedIds: Set<String> = setOf("search_friend", "add_friend", "rename_friend", "remove_friend", "link_group_member", "unlink_group_member")
        expectedIds.forEach { ruleId: String -> assertNotNull(service.getRule(ruleId)) }
        assertEquals("Remove friend?", service.getRule("remove_friend")?.confirm)
        assertEquals("Unlink friend?", service.getRule("unlink_group_member")?.confirm)
        assertTrue(runCatching { FriendService(readYaml().replace("friend_name_valid", "unregistered"), repository, resolver) }.isFailure)
        assertTrue(runCatching { FriendService(readYaml().replace("actor: user", "actor: unknown"), repository, resolver) }.isFailure)
        assertTrue(runCatching { FriendService(readYaml().replace("remove_local_friend", "unregistered"), repository, resolver) }.isFailure)
    }

    @Test
    fun searchAcceptsEveryIdentityFormatWithoutPersisting() = runBlocking {
        val inputs: List<String> = listOf("@Asha", "asha", "asha@example.com", peerId.uppercase(), InviteLink.build(peerId, "Asha"))
        inputs.forEach { input: String ->
            val result: ExecutionResult.Success = execute("search_friend", FriendRuleInput(identity = input)) as ExecutionResult.Success
            assertEquals(peerId, (result.actionOutcomes["resolve_friend_identity"] as com.just_sri.suvidha.expenses.engine.ActionResult.Success).message)
        }
        assertTrue(repository.friends.isEmpty())
        assertTrue(repository.links.isEmpty())
        assertTrue(pins.isEmpty())
    }

    @Test
    fun searchRejectsEmptyAndMalformedQueriesBeforeNetworkAccess() = runBlocking {
        listOf("", "ab", "https://evil.example/invite/?id=$peerId", "z".repeat(64)).forEach { input: String ->
            assertDenied("friend_search_query_valid", execute("search_friend", FriendRuleInput(identity = input)))
        }
        assertEquals(0, lookupCount)
    }

    @Test
    fun networkAndNotFoundErrorsRetainTheirReasonAndMakeNoWrites() = runBlocking {
        lookupFailure = IllegalStateException("Not found. No one has claimed @asha.")
        val result: ExecutionResult.ActionFailed = execute("search_friend", FriendRuleInput(identity = "@asha")) as ExecutionResult.ActionFailed
        assertEquals(lookupFailure?.message, result.reason)
        assertDenied("friend_identity_available", execute("add_friend", FriendRuleInput(name = "Asha", identity = "@asha")))
        assertTrue(repository.friends.isEmpty())
        assertTrue(pins.isEmpty())
    }

    @Test
    fun addAllowsLocalFriendAndNormalizesNamesAndKeys() = runBlocking {
        assertSuccess(execute("add_friend", FriendRuleInput(name = "  Asha  ")))
        assertEquals("Asha", repository.friends.values.single().name)
        assertTrue(repository.links.isEmpty())
        assertSuccess(execute("add_friend", FriendRuleInput(name = "Nikhil", identity = peerId.uppercase())))
        assertEquals(peerId, repository.links.values.single().memberId)
        assertEquals(42L, repository.friends.values.last().updatedAt)
    }

    @Test
    fun addResolvesUsernameOnceAndPinsOnlyAfterSaving() = runBlocking {
        assertSuccess(execute("add_friend", FriendRuleInput(name = "Asha", identity = "@ASHA")))
        assertEquals(1, lookupCount)
        assertEquals(1, repository.linkReadCount)
        assertEquals(peerId, pins["asha"])
        assertEquals(peerId, repository.links.values.single().memberId)
    }

    @Test
    fun addRejectsInvalidNameSelfIdentityAndDuplicatesWithoutPartialWrites() = runBlocking {
        listOf(" ", "x".repeat(21)).forEach { name: String ->
            assertDenied("friend_name_valid", execute("add_friend", FriendRuleInput(name = name, identity = "@asha")))
        }
        assertEquals(0, lookupCount)
        assertDenied("friend_identity_available", execute("add_friend", FriendRuleInput(name = "Me", identity = ownId)))
        assertDenied("friend_identity_available", execute("add_friend", FriendRuleInput(name = "Asha", identity = "invalid!")))
        assertSuccess(execute("add_friend", FriendRuleInput(name = "Asha", identity = peerId)))
        val friendId: String = repository.friends.keys.single()
        assertDenied("friend_identity_available", execute("add_friend", FriendRuleInput(friendId = friendId, name = "Duplicate", identity = "@asha")))
        assertEquals(1, repository.friends.size)
        assertEquals(friendId, repository.links[peerId]?.friendId)
        assertTrue(pins.isEmpty())
    }

    @Test
    fun renamePreservesContactFieldsAndIdentityLinks() = runBlocking {
        repository.friends["f"] = Friend("f", "Before", 1L, "+911234567890", "contact-1")
        repository.links[peerId] = SharedMemberFriendLinkEntity(peerId, "f", 1L)
        assertSuccess(execute("rename_friend", FriendRuleInput(friendId = "f", name = "  After  ")))
        assertEquals(Friend("f", "After", 42L, "+911234567890", "contact-1"), repository.friends["f"])
        assertEquals("f", repository.links[peerId]?.friendId)
        assertDenied("friend_name_valid", execute("rename_friend", FriendRuleInput(friendId = "f", name = " ")))
        assertDenied("friend_exists", execute("rename_friend", FriendRuleInput(friendId = "missing", name = "After")))
    }

    @Test
    fun removalDeletesOnlyFriendAndItsLinksAndAllowsReadding() = runBlocking {
        assertSuccess(execute("add_friend", FriendRuleInput(name = "Asha", identity = peerId)))
        val friendId: String = repository.friends.keys.single()
        assertSuccess(execute("remove_friend", FriendRuleInput(friendId = friendId)))
        assertTrue(repository.friends.isEmpty())
        assertTrue(repository.links.isEmpty())
        assertDenied("friend_exists", execute("remove_friend", FriendRuleInput(friendId = friendId)))
        assertSuccess(execute("add_friend", FriendRuleInput(name = "Asha again", identity = peerId)))
    }

    @Test
    fun linkingRequiresExistingFriendAndMemberAndRejectsSelfAndConflicts() = runBlocking {
        repository.friends["f"] = Friend("f", "Asha", 1L)
        repository.friends["other"] = Friend("other", "Other", 1L)
        repository.members.add("g" to peerId)
        val input: FriendRuleInput = FriendRuleInput(friendId = "f", groupId = "g", memberId = peerId)
        assertDenied("friend_exists", execute("link_group_member", input.copy(friendId = "missing")))
        assertDenied("target_group_member_exists", execute("link_group_member", input.copy(groupId = "missing")))
        repository.members.add("g" to ownId)
        assertDenied("friend_identity_available", execute("link_group_member", input.copy(memberId = ownId)))
        val previousMemberReads: Int = repository.memberReadCount
        assertSuccess(execute("link_group_member", input))
        assertEquals(previousMemberReads + 1, repository.memberReadCount)
        assertSuccess(execute("link_group_member", input))
        assertDenied("friend_identity_available", execute("link_group_member", input.copy(friendId = "other")))
        repository.members.add("g" to otherId)
        assertDenied("friend_identity_available", execute("link_group_member", input.copy(memberId = otherId)))
        assertEquals(peerId, repository.links.values.single().memberId)
    }

    @Test
    fun unlinkRequiresExactPairAndPreservesFriendAndMembership() = runBlocking {
        repository.friends["f"] = Friend("f", "Asha", 1L)
        repository.links[peerId] = SharedMemberFriendLinkEntity(peerId, "f", 1L)
        repository.members.add("g" to peerId)
        assertDenied("member_friend_link_exists", execute("unlink_group_member", FriendRuleInput(friendId = "other", memberId = peerId)))
        assertSuccess(execute("unlink_group_member", FriendRuleInput(friendId = "f", memberId = peerId)))
        assertTrue(repository.links.isEmpty())
        assertEquals(1, repository.friends.size)
        assertTrue(repository.members.contains("g" to peerId))
    }

    @Test
    fun creatingFromMemberValidatesMembershipBeforeWriting() = runBlocking {
        val input: FriendRuleInput = FriendRuleInput(name = "Asha", groupId = "g", memberId = peerId)
        assertDenied("friend_identity_available", execute("add_friend", input))
        assertTrue(repository.friends.isEmpty())
        repository.members.add("g" to peerId)
        assertSuccess(execute("add_friend", input))
        assertEquals(peerId, repository.links.values.single().memberId)
    }

    @Test
    fun failedIdentityWriteRollsBackFriendAndDoesNotPinUsername() = runBlocking {
        repository.failLinkWrite = true
        assertTrue(execute("add_friend", FriendRuleInput(name = "Asha", identity = "@asha")) is ExecutionResult.ActionFailed)
        assertTrue(repository.friends.isEmpty())
        assertTrue(repository.links.isEmpty())
        assertTrue(pins.isEmpty())
    }

    @Test
    fun transactionRechecksDuplicateIntroducedAfterPreflight() = runBlocking {
        repository.beforeTransaction = {
            repository.friends["existing"] = Friend("existing", "Already added", 1L)
            repository.links[peerId] = SharedMemberFriendLinkEntity(peerId, "existing", 1L)
        }
        assertDenied("friend_identity_available", execute("add_friend", FriendRuleInput(name = "Duplicate", identity = peerId)))
        assertEquals(setOf("existing"), repository.friends.keys)
        assertEquals("existing", repository.links[peerId]?.friendId)
    }

    @Test
    fun cancellationDuringLookupPropagatesWithoutWriting() = runBlocking {
        lookupFailure = CancellationException("Cancelled")
        try {
            execute("add_friend", FriendRuleInput(name = "Asha", identity = "@asha"))
            fail("Cancellation must propagate")
        } catch (_: CancellationException) {
            assertTrue(repository.friends.isEmpty())
            assertTrue(pins.isEmpty())
        }
    }

    @Test
    fun ownUsernameCanBeSearchedButCannotBeAdded() = runBlocking {
        val ownResolver: FriendIdentityResolver = FriendIdentityResolver({ ownId }, { ownId }, { _, _ -> fail("Self identity must never be pinned") })
        val ownService: FriendService = FriendService(readYaml(), repository, ownResolver)
        val search: ExecutionResult.Success = ownService.executeRule("search_friend", FriendRuleInput(identity = "@MyUsername"), ownId) as ExecutionResult.Success
        assertEquals(ownId, (search.actionOutcomes["resolve_friend_identity"] as com.just_sri.suvidha.expenses.engine.ActionResult.Success).message)
        val result: ExecutionResult = ownService.executeRule("add_friend", FriendRuleInput(name = "Myself", identity = "@MyUsername"), ownId)
        assertDenied("friend_identity_available", result)
        assertTrue((result as ExecutionResult.ValidationFailed).violation.reason.contains("your own public ID"))
        assertTrue(repository.friends.isEmpty())
        assertTrue(repository.links.isEmpty())
    }

    @Test
    fun preflightAndUnknownRuleNeverWrite() = runBlocking {
        assertEquals(ValidationResult.Allowed, service.canExecuteRule("add_friend", FriendRuleInput(name = "Asha", identity = peerId), ownId))
        assertTrue(repository.friends.isEmpty())
        assertTrue(execute("unknown", FriendRuleInput()) is ExecutionResult.ActionFailed)
        assertTrue(repository.friends.isEmpty())
    }

    private suspend fun execute(ruleId: String, input: FriendRuleInput): ExecutionResult = service.executeRule(ruleId, input, ownId)
    private fun assertSuccess(result: ExecutionResult): Unit = assertTrue(result.toString(), result is ExecutionResult.Success)
    private fun assertDenied(condition: String, result: ExecutionResult): Unit {
        assertTrue(result.toString(), result is ExecutionResult.ValidationFailed)
        assertEquals(condition, (result as ExecutionResult.ValidationFailed).violation.condition)
    }

    private fun readYaml(): String = listOf(File("rules/friends.yaml"), File("app/rules/friends.yaml")).first { it.exists() }.readText()

    private class FakeFriendRepository : FriendRepository {
        val friends: MutableMap<String, Friend> = mutableMapOf()
        val links: MutableMap<String, SharedMemberFriendLinkEntity> = mutableMapOf()
        val members: MutableSet<Pair<String, String>> = mutableSetOf()
        var failLinkWrite: Boolean = false
        var beforeTransaction: (() -> Unit)? = null
        var isInTransaction: Boolean = false
        var linkReadCount: Int = 0
        var memberReadCount: Int = 0

        override suspend fun <T> withTransaction(block: suspend () -> T): T {
            beforeTransaction?.invoke()
            beforeTransaction = null
            val previousFriends: Map<String, Friend> = friends.toMap()
            val previousLinks: Map<String, SharedMemberFriendLinkEntity> = links.toMap()
            isInTransaction = true
            try {
                return block()
            } catch (failure: Throwable) {
                friends.clear()
                friends.putAll(previousFriends)
                links.clear()
                links.putAll(previousLinks)
                throw failure
            } finally {
                isInTransaction = false
            }
        }

        override suspend fun findFriend(friendId: String): Friend? = friends[friendId]
        override suspend fun getLinks(): List<SharedMemberFriendLinkEntity> {
            linkReadCount++
            return links.values.toList()
        }
        override suspend fun hasMember(groupId: String, memberId: String): Boolean {
            memberReadCount++
            return (groupId to memberId) in members
        }
        override suspend fun saveFriend(friend: Friend): Unit { friends[friend.id] = friend }
        override suspend fun deleteFriend(friendId: String): Unit {
            friends.remove(friendId)
            links.entries.removeAll { it.value.friendId == friendId }
        }
        override suspend fun saveLink(link: SharedMemberFriendLinkEntity): Unit {
            if (failLinkWrite) error("Simulated link write failure")
            links[link.memberId] = link
        }
        override suspend fun deleteLink(memberId: String): Unit { links.remove(memberId) }
    }
}
