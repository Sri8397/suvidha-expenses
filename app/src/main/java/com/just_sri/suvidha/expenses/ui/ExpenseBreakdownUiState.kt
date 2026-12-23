package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedLedgerEventRecord
import com.just_sri.suvidha.expenses.domain.SettlementMethod
import com.just_sri.suvidha.expenses.domain.SharedDebtUnit
import com.just_sri.suvidha.expenses.domain.SharedLedgerAction
import com.just_sri.suvidha.expenses.domain.SharedLedgerCodec
import com.just_sri.suvidha.expenses.domain.minorAmountText
import com.just_sri.suvidha.expenses.domain.settlementMethodOf
import com.just_sri.suvidha.expenses.ui.components.SplitStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal enum class BreakdownStep { VIEW, CONFIRM, CANCELLED }

internal data class BreakdownFact(val label: String, val value: String)

internal data class BreakdownRowUiState(val label: String, val note: String?, val amountText: String, val isTotal: Boolean)

/** The expense breakdown sheet draws exactly this. */
internal data class ExpenseBreakdownUiState(
    val contextLabel: String,
    val title: String,
    val amountText: String,
    val isCancelled: Boolean,
    val facts: List<BreakdownFact>,
    val rowsHeading: String,
    val rows: List<BreakdownRowUiState>,
    val canCancel: Boolean,
)

private const val WHEN_PATTERN: String = "d MMM yyyy · h:mm a"
private const val YOU_NAME: String = "You"
private const val EVEN_SPLIT_TEXT: String = "50/50"
private const val SETTLEMENT_TEXT: String = "Settlement"
private const val DEFAULT_DIRECT_NAME: String = "Direct entry"
private const val DEFAULT_SHARED_NAME: String = "Shared expense"
private const val CANCELLED_WORD: String = "(Cancelled)"

private fun whenText(millis: Long, zone: ZoneId): String =
    DateTimeFormatter.ofPattern(WHEN_PATTERN, Locale.getDefault()).withZone(zone).format(Instant.ofEpochMilli(millis))

/** A 1-to-1 split or settlement. [canCancel] is true only for entries you sent that are still in force. */
internal fun directBreakdownState(entry: DirectMessageEntity, friendName: String, isCancelled: Boolean, canCancel: Boolean, zone: ZoneId): ExpenseBreakdownUiState {
    val settlement: SettlementMethod? = settlementMethodOf(entry.text)
    val code: String = entry.currencyCode
    val payerName: String = if (entry.isPaidBySelf) YOU_NAME else friendName
    val payerShare: Long = entry.amountMinor - entry.nonPayerShareMinor
    val ownShare: Long = if (entry.isPaidBySelf) payerShare else entry.nonPayerShareMinor
    val friendShare: Long = if (entry.isPaidBySelf) entry.nonPayerShareMinor else payerShare
    val totalText: String = minorAmountText(entry.amountMinor, code)
    val rows: List<BreakdownRowUiState> = if (settlement != null) emptyList() else listOf(
        BreakdownRowUiState(YOU_NAME, if (entry.isPaidBySelf) "paid $totalText" else null, minorAmountText(ownShare, code), false),
        BreakdownRowUiState(friendName, if (entry.isPaidBySelf) null else "paid $totalText", minorAmountText(friendShare, code), false),
        BreakdownRowUiState("Total", null, totalText, true),
    )
    return ExpenseBreakdownUiState(
        contextLabel = "1-to-1 with $friendName",
        title = settlement?.title ?: entry.text.ifBlank { DEFAULT_DIRECT_NAME },
        amountText = if (settlement != null) minorAmountText(entry.nonPayerShareMinor, code) else totalText,
        isCancelled = isCancelled,
        facts = listOf(BreakdownFact("Paid by", payerName), BreakdownFact("When", whenText(entry.createdAtMillis, zone)), BreakdownFact("Split", if (settlement != null) SETTLEMENT_TEXT else EVEN_SPLIT_TEXT)),
        rowsHeading = "Who owes what",
        rows = rows,
        canCancel = canCancel && !isCancelled,
    )
}

/** A group expense. Only what the group ledger stores is shown: what each person owes the payer. */
internal fun groupBreakdownState(record: SharedLedgerEventRecord, status: SplitStatus, data: AppData, group: SharedGroupEntity, zone: ZoneId): ExpenseBreakdownUiState {
    val debts: List<SharedDebtUnit> = (runCatching { SharedLedgerCodec.toDomainEvent(record) }.getOrNull()?.action as? SharedLedgerAction.ExpenseAdded)?.debts.orEmpty()
    val payerName: String = data.label(record.actorMemberId)
    val code: String = group.currencyCode
    val owedMinor: Long = debts.sumOf { it.amountMinor }
    val isCancelled: Boolean = status == SplitStatus.CANCELLED
    val rows: List<BreakdownRowUiState> = debts.map { BreakdownRowUiState(data.label(it.debtorMemberId), "owes $payerName", minorAmountText(it.amountMinor, code), false) } +
        BreakdownRowUiState("Owed to $payerName", null, minorAmountText(owedMinor, code), true)
    return ExpenseBreakdownUiState(
        contextLabel = group.name,
        title = record.description.replace(CANCELLED_WORD, "", ignoreCase = true).trim().ifBlank { DEFAULT_SHARED_NAME },
        amountText = minorAmountText(owedMinor, code),
        isCancelled = isCancelled,
        facts = listOf(BreakdownFact("Paid by", payerName), BreakdownFact("When", whenText(record.createdAtMillis, zone)), BreakdownFact("Shared with", peopleText(debts.size))),
        rowsHeading = "Who owes what",
        rows = rows,
        canCancel = !isCancelled && record.actorMemberId == data.ownId,
    )
}

private fun peopleText(count: Int): String = if (count == 1) "1 person" else "$count people"
