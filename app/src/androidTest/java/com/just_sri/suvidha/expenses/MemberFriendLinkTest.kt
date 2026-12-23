package com.just_sri.suvidha.expenses

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.just_sri.suvidha.expenses.backup.BackupJsonCodec
import com.just_sri.suvidha.expenses.backup.ExpenseBackupRepository
import com.just_sri.suvidha.expenses.data.ExpenseDatabase
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.FriendRepository
import com.just_sri.suvidha.expenses.data.RoomFriendRepository
import com.just_sri.suvidha.expenses.data.SharedGroupRepository
import com.just_sri.suvidha.expenses.data.SharedMemberFriendLinkEntity
import com.just_sri.suvidha.expenses.data.SplitTransaction
import com.just_sri.suvidha.expenses.domain.SharedDebtUnit
import com.just_sri.suvidha.expenses.domain.SharedLedgerAction
import com.just_sri.suvidha.expenses.domain.SharedLedgerEvent
import com.just_sri.suvidha.expenses.engine.ExecutionResult
import com.just_sri.suvidha.expenses.service.FriendIdentityResolver
import com.just_sri.suvidha.expenses.service.FriendRuleInput
import com.just_sri.suvidha.expenses.service.FriendService
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MemberFriendLinkTest {
    @Test
    fun friendRulesPreserveContactFieldsLinksAndBothLedgers() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, ExpenseDatabase::class.java).build()
        try {
            val repo = SharedGroupRepository(db)
            val owner = "a".repeat(64)
            val member = "b".repeat(64)
            val service = createService(db)
            repo.createGroup("g", "Trip", "INR", owner, "Owner")
            repo.addInvitedMember("g", member)
            val friend = Friend("f", "Asha", 1, "+911234567890", "contact-1")
            db.friends().save(friend)
            db.splitTransactions().insertAll(listOf(SplitTransaction("personal", "f", 12.5, "Existing", 1)))
            repo.appendLocalEvent(SharedLedgerEvent("e", "g", owner, emptySet(), 2,
                SharedLedgerAction.ExpenseAdded("INR", listOf(SharedDebtUnit("d", owner, member, 1000)))))
            val personalBefore = db.splitTransactions().getAll()
            val sharedBefore = db.sharedLedgerEvents().getAll()

            assertTrue(service.executeRule("link_group_member", FriendRuleInput(friendId = "f", groupId = "g", memberId = member), owner) is ExecutionResult.Success)
            assertTrue(service.executeRule("rename_friend", FriendRuleInput(friendId = "f", name = "Asha renamed"), owner) is ExecutionResult.Success)
            assertEquals("f", db.sharedMemberFriendLinks().getAll().single().friendId)
            assertTrue(service.executeRule("link_group_member", FriendRuleInput(friendId = "f", groupId = "g", memberId = member), owner) is ExecutionResult.Success)
            assertEquals(1, db.friends().getAll().size)
            assertEquals("contact-1", db.friends().getAll().single().contactId)
            assertEquals("+911234567890", db.friends().getAll().single().phoneNumber)
            assertEquals("f", db.sharedMemberFriendLinks().getAll().single().friendId)
            assertEquals(personalBefore, db.splitTransactions().getAll())
            assertEquals(sharedBefore, db.sharedLedgerEvents().getAll())

            val snapshot = ExpenseBackupRepository(db).createSnapshot()
            val recovered = BackupJsonCodec.decode(BackupJsonCodec.encode(snapshot))
            assertEquals(snapshot, recovered)
            val beforeFriends = db.friends().getAll()
            assertTrue(service.executeRule("add_friend", FriendRuleInput(name = "Should roll back", groupId = "g", memberId = "c".repeat(64)), owner) is ExecutionResult.ValidationFailed)
            assertEquals(beforeFriends, db.friends().getAll())

            assertTrue(service.executeRule("unlink_group_member", FriendRuleInput(friendId = "f", memberId = member), owner) is ExecutionResult.Success)
            assertTrue(db.sharedMemberFriendLinks().getAll().isEmpty())
            assertEquals(beforeFriends, db.friends().getAll())
            assertTrue(service.executeRule("link_group_member", FriendRuleInput(friendId = "f", groupId = "g", memberId = member), owner) is ExecutionResult.Success)
            assertTrue(service.executeRule("remove_friend", FriendRuleInput(friendId = "f"), owner) is ExecutionResult.Success)
            assertTrue(db.sharedMemberFriendLinks().getAll().isEmpty())
            assertEquals(personalBefore, db.splitTransactions().getAll())
            assertEquals(sharedBefore, db.sharedLedgerEvents().getAll())
            assertEquals(2, db.sharedGroupMembers().getAll().size)
            ExpenseBackupRepository(db).replaceWith(recovered)
            assertEquals("f", db.sharedMemberFriendLinks().getAll().single().friendId)
            assertEquals("Asha renamed", db.friends().getAll().single().name)
            assertEquals(sharedBefore, db.sharedLedgerEvents().getAll())
        } finally { db.close() }
    }

    @Test
    fun concurrentAddsThroughSeparateServicesCannotDuplicateIdentity() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, ExpenseDatabase::class.java).build()
        try {
            val services = listOf(createService(database), createService(database))
            val results = coroutineScope {
                services.map { service -> async { service.executeRule("add_friend", FriendRuleInput(name = "Asha", identity = "b".repeat(64)), "a".repeat(64)) } }.awaitAll()
            }
            assertEquals(1, results.count { it is ExecutionResult.Success })
            assertEquals(1, results.count { it is ExecutionResult.ValidationFailed })
            assertEquals(1, database.friends().getAll().size)
            assertEquals(1, database.sharedMemberFriendLinks().getAll().size)
        } finally { database.close() }
    }

    @Test
    fun failingLinkWriteRollsBackActualRoomTransaction() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, ExpenseDatabase::class.java).build()
        try {
            val repository: FriendRepository = object : FriendRepository by RoomFriendRepository(database) {
                override suspend fun saveLink(link: SharedMemberFriendLinkEntity): Unit = error("Simulated write failure")
            }
            val service = createService(database, repository)
            val result = service.executeRule("add_friend", FriendRuleInput(name = "Asha", identity = "b".repeat(64)), "a".repeat(64))
            assertTrue(result is ExecutionResult.ActionFailed)
            assertTrue(database.friends().getAll().isEmpty())
            assertTrue(database.sharedMemberFriendLinks().getAll().isEmpty())
        } finally { database.close() }
    }

    private fun createService(database: ExpenseDatabase, repository: FriendRepository = RoomFriendRepository(database)): FriendService {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        return FriendService(context.assets.open("friends.yaml").bufferedReader().use { it.readText() }, repository,
            FriendIdentityResolver({ error("Unexpected network lookup") }, { error("Unexpected network lookup") }, { _, _ -> }))
    }
}
