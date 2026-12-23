package com.just_sri.suvidha.expenses.engine

import kotlinx.coroutines.CancellationException

class ActionRegistry<C> {
    private val handlers: MutableMap<String, suspend (C) -> ActionResult> = mutableMapOf()

    fun register(actionName: String, handler: suspend (C) -> ActionResult): Unit {
        handlers[actionName] = handler
    }

    fun registerValue(actionName: String, handler: suspend (C) -> String?): Unit {
        register(actionName) { context: C -> ActionResult.Success(handler(context)) }
    }

    fun registerUnit(actionName: String, handler: suspend (C) -> Unit): Unit {
        registerValue(actionName) { context: C -> handler(context); null }
    }

    suspend fun execute(actionName: String, context: C): ActionResult {
        val handler = handlers[actionName] ?: return ActionResult.Failure("No handler registered for action: $actionName")
        return try {
            handler(context)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Exception) {
            ActionResult.Failure(failure.message ?: "Failed to execute $actionName", failure)
        }
    }

    fun hasAction(actionName: String): Boolean {
        return handlers.containsKey(actionName)
    }
}
