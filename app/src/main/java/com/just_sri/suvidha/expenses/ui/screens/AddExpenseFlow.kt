package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.AddExpenseUiState
import com.just_sri.suvidha.expenses.ui.components.photoFor
import com.just_sri.suvidha.expenses.ui.components.SplitPage
import com.just_sri.suvidha.expenses.notification.AlertMark
import com.just_sri.suvidha.expenses.domain.minorAmountText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import com.just_sri.suvidha.expenses.data.ExpenseDraft
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.domain.DirectChatWire
import com.just_sri.suvidha.expenses.domain.SharedExpenseDraft
import com.just_sri.suvidha.expenses.domain.SharedSplitMoney
import com.just_sri.suvidha.expenses.domain.SplitMode
import com.just_sri.suvidha.expenses.domain.SplitOutcome
import com.just_sri.suvidha.expenses.ui.AddExpenseContext
import com.just_sri.suvidha.expenses.ui.AddExpenseInputs
import com.just_sri.suvidha.expenses.ui.AddExpenseKind
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.EARN_KIND_ID
import com.just_sri.suvidha.expenses.ui.ExpensePerson
import com.just_sri.suvidha.expenses.ui.addExpenseCategory
import com.just_sri.suvidha.expenses.ui.addExpenseOutcome
import com.just_sri.suvidha.expenses.ui.addExpenseTotalMinor
import com.just_sri.suvidha.expenses.ui.buildAddExpenseUiState
import com.just_sri.suvidha.expenses.ui.components.AddExpenseActions
import com.just_sri.suvidha.expenses.ui.components.AddExpenseSheet
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.sanitizeAmount
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor

private const val DEFAULT_DIRECT_TITLE: String = "Direct entry"
private const val DEFAULT_SHARED_TITLE: String = "Shared expense"
private const val NOTE_MAX_LENGTH: Int = 200
private const val SHARE_ENTRY_MAX_DIGITS: Int = 5
private const val OWN_ID_FALLBACK: String = "self"
private const val INVALID_AMOUNT_MESSAGE: String = "Enter a valid amount."
private const val NOT_ON_SUVIDHA_MESSAGE: String = "This contact is not on Suvidha yet, so there is no chat to split in."

/** The add-expense route used from Home and Spending: the same sheet, over an empty canvas. */
@Composable
internal fun AddExpenseRoute(data: AppData, model: AppViewModel, back: () -> Unit) {
    PageColumn {}
    AddExpenseHost(data, model, back)
}

/** Holds what has been typed. Survives rotation; the maps are rebuilt empty, which only clears per-person entries. */
private class AddExpenseForm(
    val amount: MutableState<String>,
    val note: MutableState<String>,
    val isEarn: MutableState<Boolean>,
    val category: MutableState<String>,
    val payerId: MutableState<String>,
    val modeName: MutableState<String>,
    val entries: SnapshotStateMap<String, String>,
    val excluded: SnapshotStateList<String>,
) {
    fun inputs(isBusy: Boolean): AddExpenseInputs = AddExpenseInputs(
        amount.value, note.value, isEarn.value, category.value, payerId.value, SplitMode.valueOf(modeName.value), entries.toMap(), excluded.toSet(), isBusy,
    )

    fun selectKind(kindId: String) {
        isEarn.value = kindId == EARN_KIND_ID
        category.value = ""
    }

    fun selectMode(name: String) {
        modeName.value = name
        entries.clear()
    }

    fun setEntry(personId: String, typed: String, fractionDigits: Int) {
        entries[personId] = if (modeName.value == SplitMode.EXACT.name) sanitizeAmount(typed, fractionDigits) else typed.filter(Char::isDigit).take(SHARE_ENTRY_MAX_DIGITS)
    }

    fun setIncluded(personId: String, isIncluded: Boolean) {
        if (isIncluded) excluded.remove(personId) else if (personId !in excluded) excluded.add(personId)
    }
}

@Composable
private fun rememberAddExpenseForm(ownId: String): AddExpenseForm = AddExpenseForm(
    amount = rememberSaveable { mutableStateOf("") },
    note = rememberSaveable { mutableStateOf("") },
    isEarn = rememberSaveable { mutableStateOf(false) },
    category = rememberSaveable { mutableStateOf("") },
    payerId = rememberSaveable { mutableStateOf(ownId) },
    modeName = rememberSaveable { mutableStateOf(SplitMode.EQUAL.name) },
    entries = remember { mutableStateMapOf() },
    excluded = remember { mutableStateListOf() },
)

/**
 * Adds a personal expense, or a split with a [friend] or a [group]. All rules live in the domain and UI-state mappers;
 * this host only wires taps to them and saves what they allow.
 */
@Composable
internal fun AddExpenseHost(data: AppData, model: AppViewModel, onDismiss: () -> Unit, group: SharedGroupEntity? = null, friend: Friend? = null) {
    val context: AddExpenseContext = addExpenseContext(data, model, group, friend)
    val form: AddExpenseForm = rememberAddExpenseForm(context.ownId)
    val inputs: AddExpenseInputs = form.inputs(model.busy)
    val fractionDigits: Int = SharedSplitMoney.digits(context.currencyCode)
    val actions = AddExpenseActions(
        onAmountChange = { form.amount.value = it },
        onNoteChange = { form.note.value = it },
        onKindSelect = form::selectKind,
        onCategorySelect = { form.category.value = it },
        onPayerSelect = { form.payerId.value = it },
        onModeSelect = form::selectMode,
        onEntryChange = { personId: String, typed: String -> form.setEntry(personId, typed, fractionDigits) },
        onIncludedChange = form::setIncluded,
        onSave = { saveExpense(data, model, context, inputs, group, friend, onDismiss) },
        onCancel = { if (!model.busy) onDismiss() },
    )
    val state: AddExpenseUiState = buildAddExpenseUiState(context, inputs)
    if (group != null) return SplitPage(state, actions) { FaceTile(group.name, isGroup = true) }
    if (friend != null) return SplitPage(state, actions) { FaceTile(friend.name, photoFor(data.friendKey(friend.id))) }
    AddExpenseSheet(state, actions)
}

private fun addExpenseContext(data: AppData, model: AppViewModel, group: SharedGroupEntity?, friend: Friend?): AddExpenseContext {
    val ownId: String = data.ownId ?: OWN_ID_FALLBACK
    val kind: AddExpenseKind = if (group != null) AddExpenseKind.GROUP else if (friend != null) AddExpenseKind.FRIEND else AddExpenseKind.PERSONAL
    return AddExpenseContext(
        kind = kind,
        heading = group?.let { "Split with ${it.name}" } ?: friend?.let { "Split with ${it.name}" } ?: "Money spent",
        ownId = ownId,
        others = if (group != null) groupPeople(data, group) else friend?.let { listOf(ExpensePerson(it.id, it.name)) }.orEmpty(),
        currencyCode = group?.currencyCode ?: currencyCodeFor(model.currency),
        spendCategories = model.categories,
        incomeCategories = model.incomeCategories,
        noteMaxLength = if (friend != null) DirectChatWire.MAX_TITLE_LENGTH else NOTE_MAX_LENGTH,
    )
}

private fun groupPeople(data: AppData, group: SharedGroupEntity): List<ExpensePerson> =
    data.members.filter { it.groupId == group.id && it.isActive && it.memberId != data.ownId }.map { ExpensePerson(it.memberId, data.label(it.memberId)) }

private fun saveExpense(data: AppData, model: AppViewModel, context: AddExpenseContext, inputs: AddExpenseInputs, group: SharedGroupEntity?, friend: Friend?, onDone: () -> Unit) {
    val total: Long = addExpenseTotalMinor(context, inputs)
    if (context.kind == AddExpenseKind.PERSONAL) return savePersonal(model, context, inputs, total, onDone)
    val outcome: SplitOutcome.Valid = addExpenseOutcome(context, inputs) as? SplitOutcome.Valid ?: return
    if (group != null) saveGroup(model, context, inputs, group, outcome.sharesMinor, onDone)
    else if (friend != null) saveFriend(data, model, context, inputs, friend, total, outcome.sharesMinor, onDone)
}

private fun savePersonal(model: AppViewModel, context: AddExpenseContext, inputs: AddExpenseInputs, total: Long, onDone: () -> Unit) {
    val draft = ExpenseDraft(addExpenseCategory(context, inputs), SharedSplitMoney.format(total, context.currencyCode), inputs.note.trim(), context.currencyCode)
    model.perform(model.savedMessage, onDone = onDone) {
        model.repository.addExpense(draft)
        val sign: String = if (inputs.isEarn) "+" else "−"
        val name: String = draft.note.ifBlank { draft.category }
        val state: String = if (inputs.isEarn) "Saved on your phone" else model.limitSummary()
        val detail: String = if (name.equals(draft.category, ignoreCase = true)) state else "${draft.category} · $state"
        model.noteAlert("$sign${minorAmountText(total, context.currencyCode)} · $name", detail, "expenses", if (inputs.isEarn) AlertMark.INCOME else AlertMark.ENTRY, draft.category)
        model.checkSpendAlerts()
    }
}

private fun saveGroup(model: AppViewModel, context: AddExpenseContext, inputs: AddExpenseInputs, group: SharedGroupEntity, sharesMinor: Map<String, Long>, onDone: () -> Unit) {
    val owed: Map<String, Long> = sharesMinor.filterKeys { it != context.ownId }.filterValues { it > 0L }
    val draft = SharedExpenseDraft(inputs.note.trim().ifBlank { DEFAULT_SHARED_TITLE }, owed)
    model.perform(model.savedMessage, onDone = onDone) {
        model.addSplit(group.id, draft)
        model.noteAlert("New group expense · ${group.name}", "You added ${minorAmountText(owed.values.sum(), context.currencyCode)} for ${draft.note}", "groups")
        model.backgroundSync()
    }
}

/** A 1-to-1 split is sent as a chat card, which both of you see; the share travels only when it is not half. */
private fun saveFriend(data: AppData, model: AppViewModel, context: AddExpenseContext, inputs: AddExpenseInputs, friend: Friend, total: Long, sharesMinor: Map<String, Long>, onDone: () -> Unit) {
    val title: String = inputs.note.trim().ifBlank { DEFAULT_DIRECT_TITLE }
    val canChat: Boolean = data.friendKey(friend.id) != null
    val amountInput: String = SharedSplitMoney.format(total, context.currencyCode)
    if (!canChat) model.message = NOT_ON_SUVIDHA_MESSAGE
    else if (model.addDirectSplit(friend.id, title, amountInput, inputs.payerId == context.ownId, customShareMinor(context, inputs, friend, total, sharesMinor)) {
            model.noteAlert("Bill split with ${friend.name}", "${minorAmountText(total, context.currencyCode)} for $title", "friends")
        }) onDone()
    else model.message = INVALID_AMOUNT_MESSAGE
}

/** What the person who did not pay owes, or null when it is simply half. */
private fun customShareMinor(context: AddExpenseContext, inputs: AddExpenseInputs, friend: Friend, total: Long, sharesMinor: Map<String, Long>): Long? {
    val nonPayerId: String = if (inputs.payerId == context.ownId) friend.id else context.ownId
    return (sharesMinor[nonPayerId] ?: 0L).takeIf { it != total / 2 }
}
