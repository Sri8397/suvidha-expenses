package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedLedgerEventRecord
import com.just_sri.suvidha.expenses.domain.DirectChatEntry
import com.just_sri.suvidha.expenses.domain.ApprovalStatus
import com.just_sri.suvidha.expenses.domain.SharedDebtUnit
import com.just_sri.suvidha.expenses.domain.SharedLedgerAction
import com.just_sri.suvidha.expenses.domain.SharedLedgerProjection
import com.just_sri.suvidha.expenses.domain.SharedPendingApproval
import com.just_sri.suvidha.expenses.domain.SettlementMethod
import com.just_sri.suvidha.expenses.domain.SharedLedgerCodec
import com.just_sri.suvidha.expenses.domain.minorAmountText
import com.just_sri.suvidha.expenses.domain.settlementMethodOf
import com.just_sri.suvidha.expenses.ui.components.SplitStatus
import com.just_sri.suvidha.expenses.ui.screens.formatChatTime
import java.time.ZoneId

private const val DEFAULT_DIRECT_TITLE: String = "Direct entry"
private const val DEFAULT_SHARED_TITLE: String = "Shared expense"
private const val CANCELLED_MARKER: String = "(Cancelled)"
private const val YOU_LABEL: String = "You"
private const val FOOTER_SEPARATOR: String = " • "

/**
 * Everything an expense card in a chat shows, already formatted. The card itself does no maths, no date or number
 * formatting and no cancelled-text styling: it only draws these fields.
 */
internal data class ExpenseBubbleUiState(
    val title: String,
    val amountText: String,
    val shareLabel: String?,
    val shareAmountText: String?,
    val payerText: String,
    val timeText: String,
    val isCancelled: Boolean,
    val isSentByMe: Boolean,
    val isDetailsEnabled: Boolean,
    /** A pill that replaces the share line, such as a settlement waiting for approval. */
    val statusText: String? = null,
    val statusTone: SummaryTone = SummaryTone.NEUTRAL,
    /** An approved settlement: money that moved, drawn as a small pill and not as a bill. */
    val isPayment: Boolean = false,
) {
    /** "Paid by You • 9:21 am": the footer line that must stay on one row. */
    val footerText: String get() = payerText + FOOTER_SEPARATOR + timeText
}

/** A 1-to-1 split. The payer carries any odd paisa, so the other person owes half rounded down. */
internal fun directSplitBubbleState(entry: DirectMessageEntity, friendName: String, isCancelled: Boolean, zone: ZoneId): ExpenseBubbleUiState {
    val settlement: SettlementMethod? = settlementMethodOf(entry.text)
    val isPaidBySelf: Boolean = entry.isPaidBySelf
    return ExpenseBubbleUiState(
        title = if (settlement != null) settlement.title else entry.text.ifBlank { DEFAULT_DIRECT_TITLE },
        amountText = minorAmountText(if (settlement != null) entry.nonPayerShareMinor else entry.amountMinor, entry.currencyCode),
        shareLabel = if (isCancelled || settlement != null) null else if (isPaidBySelf) "You lent" else "Your share",
        shareAmountText = if (isCancelled || settlement != null) null else minorAmountText(entry.nonPayerShareMinor, entry.currencyCode),
        payerText = if (settlement != null) settlementPayerText(isPaidBySelf, friendName) else "Paid by " + if (isPaidBySelf) YOU_LABEL else friendName,
        timeText = formatChatTime(entry.createdAtMillis, zone),
        isCancelled = isCancelled,
        isSentByMe = entry.isOutgoing,
        isDetailsEnabled = !isCancelled,
        isPayment = settlement != null && !isCancelled,
    )
}

/** A settlement the other person has not approved yet, or has declined. Approved ones read as splits. */
internal fun directSettlementBubbleState(item: DirectChatEntry, friendName: String, zone: ZoneId): ExpenseBubbleUiState {
    val entry: DirectMessageEntity = item.original
    val isDeclined: Boolean = item.approval == ApprovalStatus.DECLINED
    return ExpenseBubbleUiState(
        title = item.text,
        amountText = minorAmountText(entry.amountMinor, entry.currencyCode),
        shareLabel = null,
        shareAmountText = null,
        payerText = settlementPayerText(entry.isOutgoing, friendName),
        timeText = formatChatTime(entry.createdAtMillis, zone),
        isCancelled = false,
        isSentByMe = entry.isOutgoing,
        isDetailsEnabled = false,
        statusText = approvalText(item),
        statusTone = if (isDeclined) SummaryTone.OWE else SummaryTone.NEUTRAL,
    )
}

/** A split that waits for the other person, or was declined. It keeps the share line while it waits, so the person answering sees what they would owe. */
internal fun directSplitRequestBubbleState(item: DirectChatEntry, friendName: String, zone: ZoneId): ExpenseBubbleUiState {
    val isDeclined: Boolean = item.approval == ApprovalStatus.DECLINED
    val base: ExpenseBubbleUiState = directSplitBubbleState(item.original.copy(text = item.text), friendName, isCancelled = false, zone = zone)
    return base.copy(
        shareLabel = base.shareLabel.takeUnless { isDeclined },
        shareAmountText = base.shareAmountText.takeUnless { isDeclined },
        isDetailsEnabled = false,
        statusText = approvalText(item),
        statusTone = if (isDeclined) SummaryTone.OWE else SummaryTone.NEUTRAL,
    )
}

private fun approvalText(item: DirectChatEntry): String = when {
    item.approval == ApprovalStatus.DECLINED -> "DECLINED"
    item.isOutgoing -> WAITING_TEXT
    else -> NEEDS_ANSWER_TEXT
}

private const val WAITING_TEXT: String = "WAITING FOR APPROVAL"
private const val NEEDS_ANSWER_TEXT: String = "NEEDS YOUR APPROVAL"

private fun settlementPayerText(isPaidBySelf: Boolean, friendName: String): String = if (isPaidBySelf) "You paid $friendName" else "$friendName paid you"

/** Where a group split stands for the person reading it. Nothing counts toward a balance until its debtor approves. */
internal enum class SplitApproval { NONE, NEEDS_ANSWER, WAITING, DECLINED }

internal fun expenseDebts(record: SharedLedgerEventRecord): List<SharedDebtUnit> =
    (runCatching { SharedLedgerCodec.toDomainEvent(record) }.getOrNull()?.action as? SharedLedgerAction.ExpenseAdded)?.debts.orEmpty()

internal fun groupSplitApproval(record: SharedLedgerEventRecord, projection: SharedLedgerProjection, ownId: String?): SplitApproval {
    if (record.id !in projection.acceptedEventIds || record.description.contains(CANCELLED_MARKER, ignoreCase = true)) return SplitApproval.NONE
    val waiting: List<SharedPendingApproval> = projection.pendingApprovals.filter { it.eventId == record.id }
    val ownUnits: List<SharedDebtUnit> = expenseDebts(record).filter { it.debtorMemberId == ownId }
    return when {
        waiting.any { it.debtorMemberId == ownId } -> SplitApproval.NEEDS_ANSWER
        ownUnits.isNotEmpty() && ownUnits.none { it.id in projection.debtById } -> SplitApproval.DECLINED
        record.actorMemberId == ownId && waiting.isNotEmpty() -> SplitApproval.WAITING
        else -> SplitApproval.NONE
    }
}

/** A group expense. The amount is what the others owe the payer; the share line is about you only. */
internal fun groupSplitBubbleState(record: SharedLedgerEventRecord, status: SplitStatus, data: AppData, group: SharedGroupEntity, zone: ZoneId, approval: SplitApproval = SplitApproval.NONE): ExpenseBubbleUiState {
    val isCancelled: Boolean = status == SplitStatus.CANCELLED
    val debts: List<SharedDebtUnit> = expenseDebts(record)
    val isSentByMe: Boolean = record.actorMemberId == data.ownId
    val lentMinor: Long = debts.filter { it.creditorMemberId == data.ownId }.sumOf { it.amountMinor }
    val shareMinor: Long = debts.filter { it.debtorMemberId == data.ownId }.sumOf { it.amountMinor }
    val shareLabel: String? = when {
        isCancelled || approval == SplitApproval.DECLINED -> null
        lentMinor > 0L -> "You lent"
        shareMinor > 0L -> "Your share"
        else -> null
    }
    val ownMinor: Long = if (lentMinor > 0L) lentMinor else shareMinor
    return ExpenseBubbleUiState(
        title = record.description.replace(CANCELLED_MARKER, "", ignoreCase = true).trim().ifBlank { DEFAULT_SHARED_TITLE },
        amountText = minorAmountText(debts.sumOf { it.amountMinor }, group.currencyCode),
        shareLabel = shareLabel,
        shareAmountText = if (shareLabel == null) null else minorAmountText(ownMinor, group.currencyCode),
        payerText = "Paid by " + data.label(record.actorMemberId),
        timeText = formatChatTime(record.createdAtMillis, zone),
        isCancelled = isCancelled,
        isSentByMe = isSentByMe,
        isDetailsEnabled = true,
        statusText = when (approval) {
            SplitApproval.NEEDS_ANSWER -> NEEDS_ANSWER_TEXT
            SplitApproval.WAITING -> WAITING_TEXT
            SplitApproval.DECLINED -> "DECLINED"
            SplitApproval.NONE -> null
        },
        statusTone = if (approval == SplitApproval.DECLINED) SummaryTone.OWE else SummaryTone.NEUTRAL,
    )
}
