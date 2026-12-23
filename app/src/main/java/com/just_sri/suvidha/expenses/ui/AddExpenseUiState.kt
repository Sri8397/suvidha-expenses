package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.domain.SharedSplitMoney
import com.just_sri.suvidha.expenses.domain.SplitMode
import com.just_sri.suvidha.expenses.domain.SplitOutcome
import com.just_sri.suvidha.expenses.domain.SplitProblem
import com.just_sri.suvidha.expenses.domain.SplitRequest
import com.just_sri.suvidha.expenses.domain.MAX_SHARE_COUNT
import com.just_sri.suvidha.expenses.domain.minorAmountText
import com.just_sri.suvidha.expenses.domain.netImpactMinor
import com.just_sri.suvidha.expenses.domain.resolveSplit
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol
import com.just_sri.suvidha.expenses.ui.theme.money

internal enum class AddExpenseKind { PERSONAL, FRIEND, GROUP }

internal data class ExpensePerson(val id: String, val name: String)

/** What the sheet is adding an expense to. [others] are the people besides you who can share it. */
internal data class AddExpenseContext(
    val kind: AddExpenseKind,
    val heading: String,
    val ownId: String,
    val others: List<ExpensePerson>,
    val currencyCode: String,
    val spendCategories: List<String>,
    val incomeCategories: List<String>,
    val noteMaxLength: Int,
)

/** Everything the person has typed or tapped so far. */
internal data class AddExpenseInputs(
    val amountText: String,
    val note: String,
    val isEarn: Boolean,
    val category: String,
    val payerId: String,
    val mode: SplitMode,
    val entryTextById: Map<String, String>,
    val excludedIds: Set<String>,
    val isBusy: Boolean,
)

internal enum class SummaryTone { NEUTRAL, OWED, OWE, ERROR }

internal data class ChipUiState(val id: String, val label: String, val isSelected: Boolean)

internal data class MemberRowUiState(
    val id: String,
    val name: String,
    val canToggle: Boolean,
    val isIncluded: Boolean,
    val showsEntry: Boolean,
    val entryText: String,
    val entryPrefix: String,
    val entryPlaceholder: String,
    val shareText: String,
)

/** The add-expense sheet draws exactly this: no maths, no formatting and no rules happen in the composable. */
internal data class AddExpenseUiState(
    val heading: String,
    val currencySymbol: String,
    val fractionDigits: Int,
    val amountText: String,
    val kindChips: List<ChipUiState>,
    val categoryChips: List<ChipUiState>,
    val payerChips: List<ChipUiState>,
    val modeChips: List<ChipUiState>,
    val members: List<MemberRowUiState>,
    val entryAllowsDecimal: Boolean,
    val note: String,
    val noteMaxLength: Int,
    val summaryText: String,
    val summaryTone: SummaryTone,
    val canSave: Boolean,
    val isBusy: Boolean,
)

internal const val SPEND_KIND_ID: String = "spend"
internal const val EARN_KIND_ID: String = "earn"
private const val YOU_LABEL: String = "You"
private const val DEFAULT_CATEGORY: String = "Other"
private const val EXACT_PLACEHOLDER: String = "0"
private const val SHARES_PLACEHOLDER: String = "1"
private const val SHARES_SUFFIX: String = " shares"

internal fun addExpenseTotalMinor(context: AddExpenseContext, inputs: AddExpenseInputs): Long =
    SharedSplitMoney.parseMinor(inputs.amountText, context.currencyCode) ?: 0L

/** The category that will be saved: the chosen one when it still exists for the current kind, otherwise the first. */
internal fun addExpenseCategory(context: AddExpenseContext, inputs: AddExpenseInputs): String {
    val categories: List<String> = if (inputs.isEarn) context.incomeCategories else context.spendCategories
    return inputs.category.takeIf { it in categories } ?: categories.firstOrNull() ?: DEFAULT_CATEGORY
}

/** You first (unless left out), then the others who were not left out. */
internal fun addExpenseParticipantIds(context: AddExpenseContext, inputs: AddExpenseInputs): List<String> =
    (listOf(context.ownId) + context.others.map { it.id }).filter { it !in inputs.excludedIds }

internal fun addExpenseOutcome(context: AddExpenseContext, inputs: AddExpenseInputs): SplitOutcome {
    if (context.kind == AddExpenseKind.PERSONAL) return SplitOutcome.Empty
    val request = SplitRequest(addExpenseTotalMinor(context, inputs), inputs.mode, inputs.payerId, addExpenseParticipantIds(context, inputs), inputs.entryTextById, context.currencyCode)
    return resolveSplit(request)
}

internal fun buildAddExpenseUiState(context: AddExpenseContext, inputs: AddExpenseInputs): AddExpenseUiState {
    val isSplit: Boolean = context.kind != AddExpenseKind.PERSONAL
    val outcome: SplitOutcome = addExpenseOutcome(context, inputs)
    val summary: Pair<String, SummaryTone> = if (isSplit) splitSummary(context, inputs, outcome) else personalSummary(context, inputs)
    return AddExpenseUiState(
        heading = if (isSplit) context.heading else if (inputs.isEarn) "Add income" else context.heading,
        currencySymbol = currencySymbol(context.currencyCode),
        fractionDigits = SharedSplitMoney.digits(context.currencyCode),
        amountText = inputs.amountText,
        kindChips = if (isSplit) emptyList() else kindChips(inputs),
        categoryChips = if (isSplit) emptyList() else categoryChips(context, inputs),
        payerChips = if (context.kind == AddExpenseKind.FRIEND) payerChips(context, inputs) else emptyList(),
        modeChips = if (isSplit) modeChips(context, inputs) else emptyList(),
        members = if (isSplit) memberRows(context, inputs, outcome) else emptyList(),
        entryAllowsDecimal = inputs.mode == SplitMode.EXACT,
        note = inputs.note,
        noteMaxLength = context.noteMaxLength,
        summaryText = summary.first,
        summaryTone = summary.second,
        canSave = !inputs.isBusy && canSave(context, inputs, outcome),
        isBusy = inputs.isBusy,
    )
}

private fun canSave(context: AddExpenseContext, inputs: AddExpenseInputs, outcome: SplitOutcome): Boolean = when {
    context.kind == AddExpenseKind.PERSONAL -> addExpenseTotalMinor(context, inputs) > 0L
    outcome is SplitOutcome.Valid -> netImpactMinor(addExpenseTotalMinor(context, inputs), inputs.payerId, context.ownId, outcome.sharesMinor) != 0L
    else -> false
}

private fun kindChips(inputs: AddExpenseInputs): List<ChipUiState> = listOf(
    ChipUiState(SPEND_KIND_ID, "Spend", !inputs.isEarn),
    ChipUiState(EARN_KIND_ID, "Earn", inputs.isEarn),
)

private fun categoryChips(context: AddExpenseContext, inputs: AddExpenseInputs): List<ChipUiState> {
    val selected: String = addExpenseCategory(context, inputs)
    return (if (inputs.isEarn) context.incomeCategories else context.spendCategories).map { ChipUiState(it, it, it == selected) }
}

private fun payerChips(context: AddExpenseContext, inputs: AddExpenseInputs): List<ChipUiState> =
    (listOf(ExpensePerson(context.ownId, YOU_LABEL)) + context.others).map { ChipUiState(it.id, it.name, it.id == inputs.payerId) }

/** A 1-to-1 chat can only store an even split, so a friend gets no mode choice; groups get all four. */
private fun modeChips(context: AddExpenseContext, inputs: AddExpenseInputs): List<ChipUiState> {
    if (context.kind != AddExpenseKind.GROUP) return emptyList()
    val labels: List<Pair<SplitMode, String>> = listOf(
        SplitMode.FULL to "Full amount", SplitMode.EQUAL to "Equal",
        SplitMode.EXACT to "Exact ${currencySymbol(context.currencyCode)}", SplitMode.SHARES to "Shares",
    )
    return labels.map { (mode: SplitMode, label: String) -> ChipUiState(mode.name, label, mode == inputs.mode) }
}

private fun memberRows(context: AddExpenseContext, inputs: AddExpenseInputs, outcome: SplitOutcome): List<MemberRowUiState> {
    if (context.kind != AddExpenseKind.GROUP) return emptyList()
    val showsEntryMode: Boolean = inputs.mode == SplitMode.EXACT || inputs.mode == SplitMode.SHARES
    val people: List<ExpensePerson> = listOf(ExpensePerson(context.ownId, YOU_LABEL)) + context.others
    return people.map { person: ExpensePerson -> memberRow(context, inputs, outcome, person, showsEntryMode) }
}

private fun memberRow(context: AddExpenseContext, inputs: AddExpenseInputs, outcome: SplitOutcome, person: ExpensePerson, showsEntryMode: Boolean): MemberRowUiState {
    val isIncluded: Boolean = person.id !in inputs.excludedIds
    val isExact: Boolean = inputs.mode == SplitMode.EXACT
    val shareMinor: Long? = (outcome as? SplitOutcome.Valid)?.sharesMinor?.let { it[person.id] ?: 0L }
    return MemberRowUiState(
        id = person.id,
        name = person.name,
        canToggle = context.kind == AddExpenseKind.GROUP,
        isIncluded = isIncluded,
        showsEntry = showsEntryMode && isIncluded,
        entryText = inputs.entryTextById[person.id].orEmpty(),
        entryPrefix = if (isExact) currencySymbol(context.currencyCode) else "",
        entryPlaceholder = if (isExact) EXACT_PLACEHOLDER else SHARES_PLACEHOLDER,
        shareText = if (isIncluded && shareMinor != null) minorAmountText(shareMinor, context.currencyCode) else "",
    )
}

private fun personalSummary(context: AddExpenseContext, inputs: AddExpenseInputs): Pair<String, SummaryTone> {
    val total: Long = addExpenseTotalMinor(context, inputs)
    return when {
        total <= 0L -> "Enter an amount" to SummaryTone.NEUTRAL
        inputs.isEarn -> "Adds ${minorAmountText(total, context.currencyCode)} to your income" to SummaryTone.OWED
        else -> "Adds ${minorAmountText(total, context.currencyCode)} to your spending" to SummaryTone.NEUTRAL
    }
}

private fun splitSummary(context: AddExpenseContext, inputs: AddExpenseInputs, outcome: SplitOutcome): Pair<String, SummaryTone> = when (outcome) {
    SplitOutcome.Empty -> "Enter an amount" to SummaryTone.NEUTRAL
    is SplitOutcome.Invalid -> problemText(outcome, context.currencyCode) to SummaryTone.ERROR
    is SplitOutcome.Valid -> netSummary(context, inputs, outcome)
}

private fun problemText(problem: SplitOutcome.Invalid, currencyCode: String): String = when (problem.problem) {
    SplitProblem.NO_PARTICIPANTS -> "Choose who shares this"
    SplitProblem.NO_RECIPIENT -> "Choose someone besides the payer"
    SplitProblem.NO_SHARES -> "Give someone at least 1 share"
    SplitProblem.BAD_SHARES -> "Use 0 to ${money(MAX_SHARE_COUNT.toDouble())}$SHARES_SUFFIX each"
    SplitProblem.UNASSIGNED -> "${minorAmountText(problem.differenceMinor, currencyCode)} left to assign"
    SplitProblem.OVER_ASSIGNED -> "${minorAmountText(problem.differenceMinor, currencyCode)} over the total"
}

private fun netSummary(context: AddExpenseContext, inputs: AddExpenseInputs, outcome: SplitOutcome.Valid): Pair<String, SummaryTone> {
    val net: Long = netImpactMinor(addExpenseTotalMinor(context, inputs), inputs.payerId, context.ownId, outcome.sharesMinor)
    val amount: String = minorAmountText(kotlin.math.abs(net), context.currencyCode)
    return when {
        net > 0L -> "${debtorsText(context, outcome)} $amount" to SummaryTone.OWED
        net < 0L -> "You owe ${context.others.firstOrNull { it.id == inputs.payerId }?.name ?: YOU_LABEL} $amount" to SummaryTone.OWE
        else -> "No change to your balance" to SummaryTone.NEUTRAL
    }
}

/** "Aman owes you", "Group owes you" style lead-in for the amount others owe. */
private fun debtorsText(context: AddExpenseContext, outcome: SplitOutcome.Valid): String {
    val debtors: List<ExpensePerson> = context.others.filter { (outcome.sharesMinor[it.id] ?: 0L) > 0L }
    return when (debtors.size) {
        1 -> "${debtors.first().name} owes you"
        else -> "${debtors.size} people owe you"
    }
}
