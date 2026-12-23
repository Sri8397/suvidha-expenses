package com.just_sri.suvidha.expenses.ui

import android.app.Application
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.just_sri.suvidha.expenses.data.ExpenseDatabase
import com.just_sri.suvidha.expenses.data.RoomFriendRepository
import com.just_sri.suvidha.expenses.domain.Nip05
import com.just_sri.suvidha.expenses.engine.ActionResult
import com.just_sri.suvidha.expenses.engine.ExecutionResult
import com.just_sri.suvidha.expenses.identity.UsernameService
import com.just_sri.suvidha.expenses.service.FriendIdentityResolver
import com.just_sri.suvidha.expenses.service.FriendRuleInput
import com.just_sri.suvidha.expenses.service.FriendService
import com.just_sri.suvidha.expenses.sync.PeerSplitService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.AssumptionViolatedException
import org.junit.Test

/** Opt-in live relay check: pass the friendUsername instrumentation argument. Uses no saved ledger data. */
class OwnUsernameLookupTest {
    @Test
    fun ownUsernameResolvesAndSelfAdditionIsRejected() = runBlocking {
        val username: String = InstrumentationRegistry.getArguments().getString("friendUsername")
            ?: throw AssumptionViolatedException("Pass friendUsername to run the live relay check.")
        val application: Application = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val database: ExpenseDatabase = Room.inMemoryDatabaseBuilder(application, ExpenseDatabase::class.java).build()
        try {
            val peers: PeerSplitService = PeerSplitService(application, database)
            val usernames: UsernameService = UsernameService(application, peers.identityStore, peers.relay)
            // A local debug install can have a different identity from the user's production app.
            val ownId: String = InstrumentationRegistry.getArguments().getString("friendOwnPublicId") ?: peers.publicId()
            val service: FriendService = FriendService(application.assets.open("friends.yaml").bufferedReader().use { it.readText() },
                RoomFriendRepository(database), FriendIdentityResolver(usernames::resolve, Nip05::resolve, usernames::pin))
            val search: ExecutionResult.Success = service.executeRule("search_friend", FriendRuleInput(identity = "@$username"), ownId) as ExecutionResult.Success
            assertEquals(ownId, (search.actionOutcomes["resolve_friend_identity"] as ActionResult.Success).message)
            val addition: ExecutionResult = service.executeRule("add_friend", FriendRuleInput(name = "Myself", identity = "@$username"), ownId)
            assertTrue(addition.toString(), addition is ExecutionResult.ValidationFailed)
            val denial: ExecutionResult.ValidationFailed = addition as ExecutionResult.ValidationFailed
            assertEquals("friend_identity_available", denial.violation.condition)
            assertTrue(denial.violation.reason.contains("your own public ID"))
            assertTrue(database.friends().getAll().isEmpty())
            assertTrue(database.sharedMemberFriendLinks().getAll().isEmpty())
        } finally {
            database.close()
        }
    }
}
