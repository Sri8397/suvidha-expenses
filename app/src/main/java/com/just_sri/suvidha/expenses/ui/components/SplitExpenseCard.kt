package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedLedgerEventRecord
import com.just_sri.suvidha.expenses.domain.SharedLedgerAction
import com.just_sri.suvidha.expenses.domain.SharedLedgerCodec
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.ExpenseBubbleUiState
import com.just_sri.suvidha.expenses.ui.SplitApproval
import com.just_sri.suvidha.expenses.ui.groupSplitBubbleState
import com.just_sri.suvidha.expenses.ui.screens.DeliveryStatusIcon
import java.time.ZoneId

internal enum class SplitStatus {
    ACTIVE,
    CANCELLED
}

internal fun resolveSplitStatus(
    record: SharedLedgerEventRecord,
    events: List<SharedLedgerEventRecord>
): SplitStatus {
    if (record.description.contains("(Cancelled)", ignoreCase = true)) {
        return SplitStatus.CANCELLED
    }
    val domainEvent = runCatching { SharedLedgerCodec.toDomainEvent(record) }.getOrNull() ?: return SplitStatus.ACTIVE
    val expense = domainEvent.action as? SharedLedgerAction.ExpenseAdded ?: return SplitStatus.ACTIVE
    if (expense.debts.isEmpty()) {
        return SplitStatus.ACTIVE
    }
    val removedDebtIds: Set<String> = events.mapNotNull { eventRecord ->
        when (val action = runCatching { SharedLedgerCodec.toDomainEvent(eventRecord) }.getOrNull()?.action) {
            is SharedLedgerAction.DebtRemoved -> action.debtUnitId
            is SharedLedgerAction.DebtAnswered -> action.debtUnitId.takeUnless { action.isApproved }
            else -> null
        }
    }.toSet()
    val isCancelled: Boolean = expense.debts.all { debt -> debt.id in removedDebtIds }
    return if (isCancelled) SplitStatus.CANCELLED else SplitStatus.ACTIVE
}

@Composable
internal fun SplitExpenseCard(
    record: SharedLedgerEventRecord,
    status: SplitStatus,
    data: AppData,
    group: SharedGroupEntity,
    zone: ZoneId,
    hasLaterPeerEvent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    startsRun: Boolean = true,
    approval: SplitApproval = SplitApproval.NONE,
    onAnswer: (Boolean) -> Unit = {},
    onHide: () -> Unit = {},
) {
    val state: ExpenseBubbleUiState = groupSplitBubbleState(record, status, data, group, zone, approval)
    Column(modifier.fillMaxWidth()) {
        if (!state.isSentByMe && startsRun) SenderLabel(data.label(record.actorMemberId), record.actorMemberId)
        ExpenseBubble(state, onClick) { DeliveryStatusIcon(record.syncState, state.isSentByMe, hasLaterPeerEvent) }
        if (approval == SplitApproval.NEEDS_ANSWER) ApprovalButtons(onAnswer, onHide, Modifier.padding(top = 8.dp))
        else if (approval == SplitApproval.DECLINED) HideLink(onHide)
    }
}
