package com.just_sri.suvidha.expenses

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.just_sri.suvidha.expenses.data.ExpenseDatabase
import com.just_sri.suvidha.expenses.data.SharedGroupRepository
import com.just_sri.suvidha.expenses.domain.SharedDebtUnit
import com.just_sri.suvidha.expenses.domain.SharedLedgerAction
import com.just_sri.suvidha.expenses.domain.SharedLedgerEvent
import com.just_sri.suvidha.expenses.engine.ActionResult
import com.just_sri.suvidha.expenses.engine.ExecutionResult
import com.just_sri.suvidha.expenses.engine.ValidationResult
import com.just_sri.suvidha.expenses.service.GroupMembershipService
import com.just_sri.suvidha.expenses.service.GroupRuleInput
import com.just_sri.suvidha.expenses.service.RefreshRuleContext
import com.just_sri.suvidha.expenses.service.RefreshService
import com.just_sri.suvidha.expenses.sync.PeerSplitService
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class RuleWorkflowTest {
    private lateinit var database: ExpenseDatabase
    private lateinit var groups: SharedGroupRepository
    private lateinit var membership: GroupMembershipService
    private lateinit var refresh: RefreshService
    private val owner: String = "a".repeat(64)
    private val member: String = "b".repeat(64)

    @Before
    fun openDatabase(): Unit {
        val context: android.content.Context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, ExpenseDatabase::class.java).build()
        groups = SharedGroupRepository(database)
        val peers: PeerSplitService = PeerSplitService(context, database)
        membership = GroupMembershipService(context, database, groups, peers, peers.relay)
        refresh = RefreshService(context, database, peers)
    }

    @After
    fun closeDatabase(): Unit = database.close()

    @Test
    fun groupRulesEnforceActorsAndDeliverTypedInputsToActions() = runBlocking {
        groups.createGroup("g", "Trip", "INR", owner, "Owner")
        groups.addInvitedMember("g", member)
        assertEquals(17, membership.engine.getAllRules().size)
        val input: GroupRuleInput = GroupRuleInput(groupId = "g", actorMemberId = owner, note = "New name")
        assertTrue(membership.canExecuteRule("rename_group", input.copy(actorMemberId = member)) is ValidationResult.Denied)
        val names: MutableList<String?> = mutableListOf()
        membership.actionRegistry.registerUnit("publish_group_rename") { context: GroupRuleInput -> names.add(context.note) }
        membership.actionRegistry.registerUnit("sync_causal_ledger_event") { }
        assertTrue(membership.executeRule("rename_group", input) is ExecutionResult.Success)
        assertEquals(listOf("New name"), names)
    }

    @Test
    fun paymentRulesUseTypedDebtAndAmountWithoutAttributeMaps() = runBlocking {
        groups.createGroup("g", "Trip", "INR", owner, "Owner")
        groups.addInvitedMember("g", member)
        groups.appendLocalEvent(SharedLedgerEvent("e", "g", owner, emptySet(), 1L,
            SharedLedgerAction.ExpenseAdded("INR", listOf(SharedDebtUnit("d", owner, member, 1000L)))))
        val input: GroupRuleInput = GroupRuleInput(groupId = "g", actorMemberId = owner, debtUnitId = "d", amountMinor = 500L)
        val payments: MutableList<Pair<String, Long>> = mutableListOf()
        membership.actionRegistry.registerUnit("publish_settlement") { context: GroupRuleInput -> payments.add(context.debtUnitId to context.amountMinor) }
        assertTrue(membership.executeRule("record_payment", input.copy(amountMinor = 1001L)) is ExecutionResult.ValidationFailed)
        assertTrue(membership.executeRule("record_payment", input) is ExecutionResult.Success)
        assertEquals(listOf("d" to 500L), payments)
    }

    @Test
    fun busyRefreshRejectsWithoutChangingUiCallbacks() = runBlocking {
        assertEquals(5, refresh.engine.getAllRules().size)
        val result: ExecutionResult = refresh.manualPullRefresh({ fail("Busy state must stay unchanged") }, { fail("No status expected") }, { true })
        assertEquals("is_not_busy", (result as ExecutionResult.ValidationFailed).violation.condition)
    }

    @Test
    fun refreshFailureRunsRetryAndAlwaysClearsTypedBusyCallback() = runBlocking {
        val busyStates: MutableList<Boolean> = mutableListOf()
        val messages: MutableList<String> = mutableListOf()
        var retryRequested: Boolean = false
        refresh.actionRegistry.registerUnit("publish_pending_welcomes") { }
        refresh.actionRegistry.registerUnit("publish_pending_encrypted_events") { }
        refresh.actionRegistry.register("execute_parallel_relay_fetches") { ActionResult.Failure("Offline") }
        refresh.actionRegistry.registerUnit("schedule_background_retry_if_needed") { retryRequested = true }
        val result: ExecutionResult = refresh.manualPullRefresh({ busyStates.add(it) }, { messages.add(it) }, { false })
        assertEquals("Offline", (result as ExecutionResult.ActionFailed).reason)
        assertEquals(listOf(true, false), busyStates)
        assertEquals(listOf("Could not reach relays. Retrying in background."), messages)
        assertTrue(retryRequested)
    }

    @Test
    fun notificationRulesUseTypedEventAndRejectPreviouslySeenEvents() = runBlocking {
        groups.createGroup("g", "Trip", "INR", owner, "Owner")
        val event: SharedLedgerEvent = SharedLedgerEvent("e", "g", member, emptySet(), 1L,
            SharedLedgerAction.ExpenseAdded("INR", listOf(SharedDebtUnit("d", member, owner, 1000L))))
        val amounts: MutableList<String> = mutableListOf()
        refresh.conditionRegistry.registerPredicate("notifications_enabled", "Disabled") { true }
        refresh.actionRegistry.registerUnit("post_system_notification") { context: RefreshRuleContext -> amounts.add(context.formattedAmount) }
        val context: RefreshRuleContext = RefreshRuleContext(ledgerEvent = event, isNewEvent = true, ownPublicId = owner)
        assertTrue(refresh.engine.execute("inbound_expense_notification", context) is ExecutionResult.Success)
        assertEquals(listOf("₹ 10.00"), amounts)
        assertTrue(refresh.engine.execute("inbound_expense_notification", context.copy(isNewEvent = false)) is ExecutionResult.ValidationFailed)
        assertTrue(refresh.engine.execute("inbound_expense_notification", context.copy(ownPublicId = member)) is ExecutionResult.ValidationFailed)
        assertEquals(1, amounts.size)
    }
}
