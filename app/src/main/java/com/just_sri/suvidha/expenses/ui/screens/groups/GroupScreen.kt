package com.just_sri.suvidha.expenses.ui.screens.groups

import com.just_sri.suvidha.expenses.ui.components.HelpText
import com.just_sri.suvidha.expenses.ui.components.GroupBalancesActions
import com.just_sri.suvidha.expenses.ui.components.GroupBalancesSheet
import com.just_sri.suvidha.expenses.ui.BalancesView
import com.just_sri.suvidha.expenses.ui.GroupBalancesUiState
import com.just_sri.suvidha.expenses.ui.buildGroupBalancesUiState
import com.just_sri.suvidha.expenses.domain.SharedLedgerProjection
import com.just_sri.suvidha.expenses.ui.components.AppSheet
import com.just_sri.suvidha.expenses.ui.components.SheetButtons
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedGroupMemberEntity
import com.just_sri.suvidha.expenses.domain.SharedDebtBalance
import com.just_sri.suvidha.expenses.domain.SharedSplitMoney
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.ConfirmDialog
import com.just_sri.suvidha.expenses.ui.components.ErrorText
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.minorMoney
import com.just_sri.suvidha.expenses.ui.screens.ChatScreen
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol
import kotlinx.coroutines.delay
import com.just_sri.suvidha.expenses.ui.components.ChatHeader
import com.just_sri.suvidha.expenses.ui.components.BalanceStrip
import kotlin.math.abs

@Composable
internal fun GroupScreen(group: SharedGroupEntity, data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    var isBalancesOpen: Boolean by rememberSaveable(group.id) { mutableStateOf(false) }
    var balancesView: String by rememberSaveable(group.id) { mutableStateOf(BalancesView.NET.name) }
    var menu: Boolean by remember { mutableStateOf(false) }
    var payment: SharedDebtBalance? by remember { mutableStateOf(null) }
    var removeDebt: SharedDebtBalance? by remember { mutableStateOf(null) }
    var selectedMember: SharedGroupMemberEntity? by remember { mutableStateOf(null) }
    var amount: String by remember { mutableStateOf("") }
    var error: String? by remember { mutableStateOf(null) }
    val projection: SharedLedgerProjection = remember(group, data.events, data.members) { data.projection(group) }
    val members: List<SharedGroupMemberEntity> = data.members.filter { it.groupId == group.id && (it.isActive || projection.balanceByMemberId.getOrDefault(it.memberId, 0) != 0L) }
    val debts: List<SharedDebtBalance> = projection.debtById.values.filter { it.remainingAmountMinor > 0 }
    val ownNetMinor: Long = data.ownId?.let { projection.balanceByMemberId[it] } ?: 0L
    // Await each pass and stop polling when the screen leaves the foreground.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(group.id, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(4000)
                if (!model.busy) model.backgroundSync().join()
            }
        }
    }
    val startPayment: (SharedDebtBalance) -> Unit = { debt: SharedDebtBalance ->
        selectedMember = null
        isBalancesOpen = false
        payment = debt.takeIf { data.ownId == it.creditorMemberId || data.ownId == it.debtorMemberId }
        amount = SharedSplitMoney.format(debt.remainingAmountMinor, group.currencyCode)
        error = null
    }
    val member: SharedGroupMemberEntity? = selectedMember
    if (member != null) {
        BackHandler { selectedMember = null }
        MemberDetailScreen(
            member = member,
            group = group,
            data = data,
            balance = projection.balanceByMemberId.getOrDefault(member.memberId, 0L),
            debts = debts,
            back = { selectedMember = null },
            onSettleDebt = startPayment
        )
    } else {
        PageColumn {
            ChatHeader(group.name, peopleText(data.members.count { it.groupId == group.id && it.isActive }), onBack = back, onOpen = { navigate("members/${group.id}") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton({ menu = true }, Modifier.size(48.dp)) { Icon(Icons.Outlined.MoreVert, "Group options") }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem({ Text("View balances") }, { menu = false; isBalancesOpen = true })
                            DropdownMenuItem({ Text("Group settings") }, { menu = false; navigate("members/${group.id}") })
                            DropdownMenuItem({ Text("Sync now") }, { menu = false; model.sync() }, enabled = !model.busy)
                        }
                    }
                }
            }
            BalanceStrip(
                label = if (ownNetMinor == 0L) "All settled up" else if (ownNetMinor > 0) "You're owed" else "You owe",
                amount = if (ownNetMinor == 0L) null else minorMoney(abs(ownNetMinor), group.currencyCode),
                isOwedToYou = ownNetMinor > 0, action = "Balances", onClick = { isBalancesOpen = true },
            )
            if (projection.pendingEventIds.isNotEmpty()) {
                HelpText("Some updates are missing. Sync to finish.", Modifier.padding(horizontal = 20.dp, vertical = 2.dp))
            }
            if (projection.rejectedEvents.isNotEmpty()) {
                Box(Modifier.padding(horizontal = 20.dp, vertical = 2.dp)) {
                    ErrorText("${projection.rejectedEvents.size} conflicting updates could not be applied.")
                }
            }
            ChatScreen(
                group = group,
                data = data,
                model = model, navigate = navigate,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
    }
    if (isBalancesOpen) {
        val state: GroupBalancesUiState = buildGroupBalancesUiState(
            view = BalancesView.valueOf(balancesView),
            memberIds = members.map { it.memberId },
            balanceByMemberId = projection.balanceByMemberId,
            ownId = data.ownId,
            currencyCode = group.currencyCode,
            nameOf = { memberId: String -> data.label(memberId) },
            payableDebtUnitId = { toId: String -> debts.firstOrNull { it.debtorMemberId == data.ownId && it.creditorMemberId == toId }?.debtUnitId },
            claims = projection.pendingClaims,
        )
        GroupBalancesSheet(state, GroupBalancesActions(
            onViewChange = { balancesView = it.name },
            onMember = { memberId: String -> isBalancesOpen = false; selectedMember = members.firstOrNull { it.memberId == memberId } },
            onPay = { debtUnitId: String -> debts.firstOrNull { it.debtUnitId == debtUnitId }?.let(startPayment) },
            onAnswer = { claimId: String, isApproved: Boolean -> model.perform(if (isApproved) "Payment approved" else "Payment declined") { model.resolvePaymentClaim(group.id, claimId, isApproved) } },
            onClose = { isBalancesOpen = false },
        ))
    }
    payment?.let { debt ->
        val isCreditor: Boolean = debt.creditorMemberId == data.ownId
        val submit: () -> Unit = {
            val value: Long? = SharedSplitMoney.parseMinor(amount, group.currencyCode)
            if (value == null || value !in 1..debt.remainingAmountMinor) error = "Enter an amount up to ${minorMoney(debt.remainingAmountMinor, group.currencyCode)}."
            else if (isCreditor) model.perform("Payment recorded", { payment = null }) { model.recordPayment(group.id, debt.debtUnitId, value) }
            else model.perform("Sent for approval", { payment = null }) { model.claimPayment(group.id, debt.debtUnitId, value) }
        }
        val message: String = if (isCreditor) "Money already received. Updates the balance." else "${data.label(debt.creditorMemberId)} will be asked to approve this before your balance changes."
        AppSheet(if (isCreditor) "Record a payment" else "I paid", { payment = null }, message, model.busy,
            actions = { SheetButtons(if (isCreditor) "Record payment" else "Send for approval", submit, { payment = null }, model.busy) }) {
            InputField(amount, { amount = it.take(20); error = null }, "Amount", "Paid (${currencySymbol(group.currencyCode)})", keyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            ErrorText(error)
            if (isCreditor) TextButton({ payment = null; removeDebt = debt }, enabled = !model.busy) { Text("Delete debt", color = Danger) }
        }
    }
    removeDebt?.let { debt -> ConfirmDialog("Delete outstanding debt?", "Removed for everyone. History stays.", "Delete", { removeDebt = null },
        { model.perform("Debt removed", { removeDebt = null }) { model.deleteDebt(group.id, debt.debtUnitId) } }, model.busy) }
}

private fun peopleText(count: Int): String = if (count == 1) "1 person" else "$count people"
