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
import java.time.LocalDate
import com.just_sri.suvidha.expenses.domain.splitCategory


internal data class BreakdownFact(val label: String, val value: String)

/** One person's part of a bill. [memberId] finds their photo. */
internal data class BreakdownRowUiState(val label: String, val note: String?, val amountText: String, val isSelf: Boolean, val memberId: String = "")

/** Who the bill was with: the row at the top of its details, which opens them. */
internal data class BillParty(val name: String, val kind: String, val route: String, val photoKey: String?, val isGroup: Boolean)

/** The bill details page draws exactly this. */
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

private const val DATE_PATTERN: String = "d MMM yyyy"
private const val YOU_NAME: String = "You"
private const val SETTLEMENT_TEXT: String = "Settlement"
private const val DEFAULT_DIRECT_NAME: String = "Direct entry"
private const val DEFAULT_SHARED_NAME: String = "Shared expense"
private const val CANCELLED_WORD: String = "(Cancelled)"
private const val BREAKDOWN_HEADING: String = "Split breakdown"
private const val NOT_INCLUDED: String = "Not included"
private const val ENTRY_ID_LENGTH: Int = 8

private fun dateText(millis: Long, zone: ZoneId): String {
    val date: LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    val text: String = DateTimeFormatter.ofPattern(DATE_PATTERN, Locale.getDefault()).format(date)
    return when (date) {
        LocalDate.now(zone) -> "Today · $text"
        LocalDate.now(zone).minusDays(1) -> "Yesterday · $text"
        else -> text
    }
}

/** The details every bill lists; the category is read from its name and left out when that says nothing. */
private fun billFacts(totalLabel: String, total: String, payer: String, title: String, millis: Long, id: String, zone: ZoneId): List<BreakdownFact> {
    val category: String = splitCategory(title).replaceFirstChar { it.uppercase() }
    return listOfNotNull(BreakdownFact(totalLabel, total), BreakdownFact("Paid by", payer), category.takeIf { it.isNotEmpty() }?.let { BreakdownFact("Category", it) },
        BreakdownFact("Date", dateText(millis, zone)), BreakdownFact("Entry ID", id.take(ENTRY_ID_LENGTH)))
}

/** What stands under a name: what they paid, whom they owe, or that they have no share. */
private fun shareNote(isPayer: Boolean, shareMinor: Long, total: String, owedTo: String): String = when {
    isPayer -> "Paid $total"
    shareMinor > 0L -> "Owes $owedTo"
    else -> NOT_INCLUDED
}

/** A 1-to-1 split or settlement. [canCancel] is true only for entries you sent that are still in force. */
internal fun directBreakdownState(entry: DirectMessageEntity, friendName: String, isCancelled: Boolean, canCancel: Boolean, zone: ZoneId, ownId: String = ""): ExpenseBreakdownUiState {
    val settlement: SettlementMethod? = settlementMethodOf(entry.text)
    val code: String = entry.currencyCode
    val payerShare: Long = entry.amountMinor - entry.nonPayerShareMinor
    val ownShare: Long = if (entry.isPaidBySelf) payerShare else entry.nonPayerShareMinor
    val friendShare: Long = if (entry.isPaidBySelf) entry.nonPayerShareMinor else payerShare
    val totalText: String = minorAmountText(entry.amountMinor, code)
    val title: String = settlement?.title ?: entry.text.ifBlank { DEFAULT_DIRECT_NAME }
    val payerName: String = if (entry.isPaidBySelf) YOU_NAME else friendName
    val rows: List<BreakdownRowUiState> = if (settlement != null) emptyList() else listOf(
        BreakdownRowUiState(YOU_NAME, shareNote(entry.isPaidBySelf, ownShare, totalText, friendName), minorAmountText(ownShare, code), true, ownId),
        BreakdownRowUiState(friendName, shareNote(!entry.isPaidBySelf, friendShare, totalText, "you"), minorAmountText(friendShare, code), false, entry.friendId),
    )
    val amountText: String = if (settlement != null) minorAmountText(entry.nonPayerShareMinor, code) else totalText
    return ExpenseBreakdownUiState(
        contextLabel = if (settlement != null) SETTLEMENT_TEXT else "1-to-1 with $friendName",
        title = title,
        amountText = amountText,
        isCancelled = isCancelled,
        facts = billFacts(if (settlement != null) "Amount" else "Total bill", amountText, payerName, title, entry.createdAtMillis, entry.id, zone),
        rowsHeading = BREAKDOWN_HEADING,
        rows = rows,
        canCancel = canCancel && !isCancelled,
    )
}

/** A group expense. Only what the group ledger stores is shown: what each person owes the payer. */
internal fun groupBreakdownState(record: SharedLedgerEventRecord, status: SplitStatus, data: AppData, group: SharedGroupEntity, zone: ZoneId): ExpenseBreakdownUiState {
    val debts: List<SharedDebtUnit> = (runCatching { SharedLedgerCodec.toDomainEvent(record) }.getOrNull()?.action as? SharedLedgerAction.ExpenseAdded)?.debts.orEmpty()
    val isOwn: Boolean = record.actorMemberId == data.ownId
    val payerName: String = if (isOwn) YOU_NAME else data.label(record.actorMemberId)
    val code: String = group.currencyCode
    val owedText: String = minorAmountText(debts.sumOf { it.amountMinor }, code)
    val title: String = record.description.replace(CANCELLED_WORD, "", ignoreCase = true).trim().ifBlank { DEFAULT_SHARED_NAME }
    val isCancelled: Boolean = status == SplitStatus.CANCELLED
    val owedTo: String = if (isOwn) "you" else payerName
    val rows: List<BreakdownRowUiState> = debts.map { debt: SharedDebtUnit ->
        val isSelf: Boolean = debt.debtorMemberId == data.ownId
        BreakdownRowUiState(if (isSelf) YOU_NAME else data.label(debt.debtorMemberId), "Owes $owedTo", minorAmountText(debt.amountMinor, code), isSelf, debt.debtorMemberId)
    }
    return ExpenseBreakdownUiState(
        contextLabel = group.name,
        title = title,
        amountText = owedText,
        isCancelled = isCancelled,
        facts = billFacts("Shared amount", owedText, payerName, title, record.createdAtMillis, record.id, zone),
        rowsHeading = BREAKDOWN_HEADING,
        rows = rows,
        canCancel = !isCancelled && isOwn,
    )
}
