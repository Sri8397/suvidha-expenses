package com.just_sri.suvidha.expenses.engine

class ConditionRegistry<C> {
    private val evaluators: MutableMap<String, suspend (C) -> ValidationResult> = mutableMapOf()
    private val preparations: MutableMap<String, suspend (C) -> ValidationResult> = mutableMapOf()
    private val actorEvaluators: MutableMap<String, suspend (C) -> ValidationResult> = mutableMapOf()

    /** Guards a rule's `actor:` value; it is checked before any of the rule's conditions. */
    fun registerActor(actorName: String, evaluator: suspend (C) -> ValidationResult): Unit {
        actorEvaluators[actorName] = evaluator
    }

    fun hasActor(actorName: String): Boolean {
        return actorEvaluators.containsKey(actorName)
    }

    fun register(conditionName: String, evaluator: suspend (C) -> ValidationResult): Unit {
        preparations.remove(conditionName)
        evaluators[conditionName] = evaluator
    }

    fun registerPredicate(conditionName: String, failureReason: String, predicate: suspend (C) -> Boolean): Unit {
        register(conditionName) { context: C ->
            val isAllowed: Boolean = predicate(context)
            if (isAllowed) ValidationResult.Allowed else ValidationResult.Denied(conditionName, failureReason)
        }
    }

    /** Input-only checks and network lookups run once before the write scope. */
    fun registerPreparation(conditionName: String, evaluator: suspend (C) -> ValidationResult): Unit {
        preparations[conditionName] = evaluator
    }

    suspend fun prepare(rule: Rule, context: C): ValidationResult {
        val actorResult: ValidationResult = actorEvaluators[rule.actor]?.invoke(context) ?: ValidationResult.Allowed
        if (actorResult is ValidationResult.Denied) return actorResult
        for (name: String in rule.conditions) {
            val result: ValidationResult = preparations[name]?.invoke(context) ?: continue
            if (result is ValidationResult.Denied) return result
        }
        return ValidationResult.Allowed
    }

    /** State-dependent checks run inside the execution scope, immediately before actions. */
    suspend fun validate(rule: Rule, context: C): ValidationResult {
        rule.conditions.forEach { conditionName: String ->
            if (conditionName !in evaluators && conditionName in preparations) return@forEach
            val evaluator = evaluators[conditionName] ?: return ValidationResult.Denied(conditionName, "Missing evaluator for condition: $conditionName")
            val result: ValidationResult = evaluator(context)
            if (result is ValidationResult.Denied) return result
        }
        return ValidationResult.Allowed
    }

    fun hasCondition(conditionName: String): Boolean {
        return conditionName in evaluators || conditionName in preparations
    }
}
