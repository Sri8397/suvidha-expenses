package com.just_sri.suvidha.expenses.engine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class RuleExecutionTest {
    private data class Input(val name: String, var resolvedName: String = "")
    private val conditions: ConditionRegistry<Input> = ConditionRegistry()
    private val actions: ActionRegistry<Input> = ActionRegistry()
    private val rule: Rule = Rule("save", "user", listOf("name_valid", "identity_available"), listOf("write"))
    private val engine: RuleEngine<Input> = RuleEngine(conditions, actions, mapOf(rule.id to rule), requireActors = true)

    @Test
    fun preparationRunsOnceBeforeScopeAndStateChecksRunOnceInsideIt() = runBlocking {
        val calls: MutableList<String> = mutableListOf()
        conditions.registerActor("user") { calls.add("actor"); ValidationResult.Allowed }
        conditions.registerPreparation("name_valid") { calls.add("name"); ValidationResult.Allowed }
        conditions.register("identity_available") { calls.add("state"); ValidationResult.Allowed }
        conditions.registerPreparation("identity_available") { input: Input ->
            calls.add("lookup")
            input.resolvedName = input.name.uppercase()
            ValidationResult.Allowed
        }
        actions.registerValue("write") { input: Input -> calls.add("write"); input.resolvedName }
        val result: ExecutionResult = engine.execute("save", Input("Asha")) { execute ->
            calls.add("enter")
            execute().also { calls.add("exit") }
        }
        assertEquals(listOf("actor", "name", "lookup", "enter", "state", "write", "exit"), calls)
        assertEquals("ASHA", ((result as ExecutionResult.Success).actionOutcomes["write"] as ActionResult.Success).message)
    }

    @Test
    fun rejectedActorNeverPreparesOrEntersScope() = runBlocking {
        conditions.registerActor("user") { ValidationResult.Denied("user", "Denied") }
        conditions.registerPreparation("name_valid") { fail("Must not prepare"); ValidationResult.Allowed }
        val result: ExecutionResult = engine.execute("save", Input("Asha")) { fail("Must not enter scope"); it() }
        assertEquals("user", (result as ExecutionResult.ValidationFailed).violation.condition)
    }

    @Test
    fun invalidInputSkipsLookupTransactionAndActions() = runBlocking {
        conditions.registerActor("user") { ValidationResult.Allowed }
        conditions.registerPreparation("name_valid") { ValidationResult.Denied("name_valid", "Invalid name") }
        conditions.registerPreparation("identity_available") { fail("Must not look up"); ValidationResult.Allowed }
        val result: ExecutionResult = engine.execute("save", Input("")) { fail("Must not enter scope"); it() }
        assertEquals("name_valid", (result as ExecutionResult.ValidationFailed).violation.condition)
    }

    @Test
    fun stateDenialInsideScopePreventsActions() = runBlocking {
        conditions.registerActor("user") { ValidationResult.Allowed }
        conditions.registerPreparation("name_valid") { ValidationResult.Allowed }
        conditions.register("identity_available") { ValidationResult.Denied("identity_available", "Already saved") }
        actions.registerUnit("write") { fail("Must not write") }
        var enteredScope: Boolean = false
        val result: ExecutionResult = engine.execute("save", Input("Asha")) { execute -> enteredScope = true; execute() }
        assertTrue(enteredScope)
        assertEquals("identity_available", (result as ExecutionResult.ValidationFailed).violation.condition)
    }

    @Test
    fun simultaneousRunsKeepTypedContextsIndependent() = runBlocking {
        conditions.registerActor("user") { ValidationResult.Allowed }
        conditions.registerPreparation("name_valid") { ValidationResult.Allowed }
        conditions.registerPreparation("identity_available") { input: Input -> input.resolvedName = input.name.uppercase(); ValidationResult.Allowed }
        actions.registerValue("write") { input: Input -> input.resolvedName }
        val results: List<String?> = listOf("Asha", "Nikhil").map { name: String ->
            async { ((engine.execute("save", Input(name)) as ExecutionResult.Success).actionOutcomes["write"] as ActionResult.Success).message }
        }.awaitAll()
        assertEquals(listOf("ASHA", "NIKHIL"), results)
    }

    @Test
    fun cancellationStillRunsFailureAndFinallyHooks() = runBlocking {
        val hooks: MutableList<String> = mutableListOf()
        engine.registerRule(Rule("cancel", "user", actions = listOf("cancel"), onFailure = listOf("retry"), finallyActions = listOf("clear_busy")))
        conditions.registerActor("user") { ValidationResult.Allowed }
        actions.registerUnit("cancel") { throw CancellationException("Cancelled") }
        actions.registerUnit("retry") { hooks.add("retry") }
        actions.registerUnit("clear_busy") { hooks.add("clear") }
        try {
            engine.execute("cancel", Input("Asha"))
            fail("Cancellation must propagate")
        } catch (_: CancellationException) {
            assertEquals(listOf("retry", "clear"), hooks)
        }
    }

    @Test
    fun sharedActionHandlingPreservesFailureReasonsAndSuccessValues() = runBlocking {
        actions.registerValue("lookup") { throw IllegalStateException("Not found") }
        assertEquals("Not found", (actions.execute("lookup", Input("Asha")) as ActionResult.Failure).reason)
        actions.registerValue("lookup") { input: Input -> input.name }
        assertEquals("Asha", (actions.execute("lookup", Input("Asha")) as ActionResult.Success).message)
        assertTrue(runCatching { ExecutionResult.ActionFailed("save", "write", "Disk full").requireSuccess() }.exceptionOrNull()?.message == "Disk full")
    }
}
