package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.domain.SharedPaymentClaim
import com.just_sri.suvidha.expenses.domain.SimplifiedTransfer
import com.just_sri.suvidha.expenses.domain.minorAmountText
import com.just_sri.suvidha.expenses.domain.simplifyDebts

internal enum class BalancesView(val label: String) { NET("Net balances"), SIMPLIFIED("Simplified debts") }

internal data class NetBalanceRowUiState(val memberId: String, val name: String, val word: String, val amountText: String, val tone: SummaryTone)

/** [payDebtUnitId] is the recorded debt a Pay tap settles; null hides the button (not your payment, or no debt to record against). */
internal data class TransferRowUiState(val fromName: String, val verb: String, val toName: String, val amountText: String, val payDebtUnitId: String?)

/** One reported payment. [canAnswer] is true only for the person who is owed. */
internal data class ClaimRowUiState(val claimEventId: String, val text: String, val amountText: String, val canAnswer: Boolean)

/** The group balances sheet draws exactly this. */
internal data class GroupBalancesUiState(
    val view: BalancesView,
    val intro: String,
    val nets: List<NetBalanceRowUiState>,
    val transfers: List<TransferRowUiState>,
    val claims: List<ClaimRowUiState>,
)

private const val YOU_NAME: String = "You"

/**
 * [memberIds] are the people to list, in order. [balanceByMemberId] is positive for is owed, negative for owes.
 * [payableDebtUnitId] answers which recorded debt of yours a payment to that member settles, if any.
 */
internal fun buildGroupBalancesUiState(
    view: BalancesView,
    memberIds: List<String>,
    balanceByMemberId: Map<String, Long>,
    ownId: String?,
    currencyCode: String,
    nameOf: (String) -> String,
    payableDebtUnitId: (String) -> String?,
    claims: List<SharedPaymentClaim> = emptyList(),
): GroupBalancesUiState {
    val transfers: List<SimplifiedTransfer> = simplifyDebts(balanceByMemberId)
    return GroupBalancesUiState(
        view = view,
        intro = if (view == BalancesView.NET) "Who is ahead or behind overall in this group." else transfersIntro(transfers.size),
        nets = memberIds.map { netRow(it, balanceByMemberId.getOrDefault(it, 0L), currencyCode, nameOf) },
        transfers = transfers.map { transferRow(it, ownId, currencyCode, nameOf, payableDebtUnitId) },
        claims = claims.map { claimRow(it, ownId, currencyCode, nameOf) },
    )
}

private fun claimRow(claim: SharedPaymentClaim, ownId: String?, currencyCode: String, nameOf: (String) -> String): ClaimRowUiState {
    val text: String = when (ownId) {
        claim.creditorMemberId -> "${nameOf(claim.debtorMemberId)} says they paid you"
        claim.debtorMemberId -> "Waiting for ${nameOf(claim.creditorMemberId)} to approve"
        else -> "${nameOf(claim.debtorMemberId)} says they paid ${nameOf(claim.creditorMemberId)}"
    }
    return ClaimRowUiState(claim.eventId, text, minorAmountText(claim.amountMinor, currencyCode), ownId == claim.creditorMemberId)
}

private fun transfersIntro(count: Int): String = when (count) {
    0 -> "Everyone is settled up."
    1 -> "1 payment settles everyone."
    else -> "$count payments settle everyone."
}

private fun netRow(memberId: String, balance: Long, currencyCode: String, nameOf: (String) -> String): NetBalanceRowUiState {
    val amount: String = minorAmountText(kotlin.math.abs(balance), currencyCode)
    return when {
        balance > 0L -> NetBalanceRowUiState(memberId, nameOf(memberId), "is owed", "+$amount", SummaryTone.OWED)
        balance < 0L -> NetBalanceRowUiState(memberId, nameOf(memberId), "owes", "−$amount", SummaryTone.OWE)
        else -> NetBalanceRowUiState(memberId, nameOf(memberId), "settled", amount, SummaryTone.NEUTRAL)
    }
}

private fun transferRow(transfer: SimplifiedTransfer, ownId: String?, currencyCode: String, nameOf: (String) -> String, payableDebtUnitId: (String) -> String?): TransferRowUiState =
    TransferRowUiState(
        fromName = nameOf(transfer.fromMemberId),
        verb = if (transfer.fromMemberId == ownId) "pay" else "pays",
        toName = nameOf(transfer.toMemberId),
        amountText = minorAmountText(transfer.amountMinor, currencyCode),
        payDebtUnitId = if (transfer.fromMemberId == ownId) payableDebtUnitId(transfer.toMemberId) else null,
    )
