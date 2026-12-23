package com.just_sri.suvidha.expenses.ui.screens.groups

import com.just_sri.suvidha.expenses.ui.components.HelpText
import com.just_sri.suvidha.expenses.constants.SheetHeight
import com.just_sri.suvidha.expenses.ui.components.AppSheet
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.PrimaryButton
import com.just_sri.suvidha.expenses.ui.components.SearchField
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import com.just_sri.suvidha.expenses.ui.components.ListDivider
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import com.just_sri.suvidha.expenses.ui.theme.supportedCurrencies

private const val CURRENCY_LIST_MAX_DP: Int = 420

@Composable
private fun CurrencyPickerDialog(selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    AppSheet("Group currency", onDismiss, height = SheetHeight.LARGE) {
        LazyColumn(Modifier.heightIn(max = CURRENCY_LIST_MAX_DP.dp)) {
            itemsIndexed(supportedCurrencies, key = { _, currency -> currency.first }) { index, (value, label) ->
                Column {
                    LedgerRow(label, currencyCodeFor(value), avatar = false, onClick = { onSelect(value) }, trailing = { RadioButton(value == selected, null) })
                    if (index < supportedCurrencies.lastIndex) ListDivider()
                }
            }
        }
    }
}

@Composable
internal fun NewGroupScreen(data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var symbol by rememberSaveable { mutableStateOf(model.currency) }
    var currencyMenu by remember { mutableStateOf(false) }
    val chosen = remember { mutableStateMapOf<String, Boolean>() }
    var search by rememberSaveable { mutableStateOf("") }
    val friends = data.friends.filter { it.name.contains(search.trim(), true) }
    PageColumn {
        PageHeader("New group", back)
        PageList {
            item { InputField(name, { name = it.take(80) }, "e.g. Trip to Goa", "Group name *") }
            item {
                SecondaryButton("Currency · ${currencyCodeFor(symbol)} ($symbol)", { currencyMenu = true })
                if (currencyMenu) CurrencyPickerDialog(symbol, { symbol = it; currencyMenu = false }, { currencyMenu = false })
            }
            item { SectionHeading("Add friends", "${chosen.values.count { it }} selected") }
            item { HelpText("Selected friends get an invite.") }
            item { SearchField(search, { search = it }, "Search friends") }
            item { TextButton({ navigate("new-friend") }) { Text("Add a new friend") } }
            if (friends.isEmpty()) item { EmptyState("No friends to show", "Add a friend, or invite someone later.") }
            itemsIndexed(friends, key = { _, friend -> friend.id }) { _, friend ->
                Panel { LedgerRow(friend.name, if (data.friendKey(friend.id) == null) "Add a public ID to invite this friend" else "Ready to invite",
                    trailing = { Checkbox(chosen[friend.id] == true, { chosen[friend.id] = it }, enabled = data.friendKey(friend.id) != null && !model.busy) }) }
            }
            item { PrimaryButton(if (model.busy) "Creating…" else "Create group", {
                if (name.isBlank()) { model.message = "Enter a group name."; return@PrimaryButton }
                var created: String? = null
                model.perform(onDone = { created?.let { navigate("group/$it") } }) {
                    val id = model.createGroup(name, currencyCodeFor(symbol)); created = id
                    val failures = mutableListOf<String>()
                    chosen.filterValues { it }.keys.forEach { friendId ->
                        val key = data.friendKey(friendId) ?: return@forEach
                        try { model.inviteMember(id, key) } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                        catch (_: Exception) { failures += data.friends.find { it.id == friendId }?.name.orEmpty() }
                    }
                    model.message = if (failures.isEmpty()) "Group created" else "Group created. Invitations need a retry for ${failures.joinToString()}. Open Members to invite again."
                }
            }, enabled = !model.busy) }
        }
    }
}
