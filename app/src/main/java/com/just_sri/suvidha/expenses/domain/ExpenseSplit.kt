package com.just_sri.suvidha.expenses.domain

import java.math.BigInteger

/** How one expense is divided between the people sharing it. */
internal enum class SplitMode { FULL, EQUAL, EXACT, SHARES }

/** Why a split cannot be saved yet. The UI turns each into a sentence. */
internal enum class SplitProblem { NO_PARTICIPANTS, NO_RECIPIENT, NO_SHARES, BAD_SHARES, UNASSIGNED, OVER_ASSIGNED }

/**
 * [participantIds] are the people dividing the cost, the payer included when they take part.
 * [entryTextById] holds what was typed per person: an exact amount for EXACT, a share count for SHARES.
 */
internal data class SplitRequest(
    val totalMinor: Long,
    val mode: SplitMode,
    val payerId: String,
    val participantIds: List<String>,
    val entryTextById: Map<String, String>,
    val currencyCode: String,
)

internal sealed interface SplitOutcome {
    /** Nothing to divide yet (no amount). */
    object Empty : SplitOutcome

    /** [differenceMinor] is how far an exact split is from the total; zero for the other problems. */
    data class Invalid(val problem: SplitProblem, val differenceMinor: Long = 0L) : SplitOutcome

    /** Every person's share in minor units. The shares always add up to the total. */
    data class Valid(val sharesMinor: Map<String, Long>) : SplitOutcome
}

private const val DEFAULT_SHARE_COUNT: Int = 1
internal const val MAX_SHARE_COUNT: Int = 10_000

internal fun resolveSplitShareCount(text: String): Int? =
    if (text.isBlank()) DEFAULT_SHARE_COUNT else text.trim().toIntOrNull()?.takeIf { it in 0..MAX_SHARE_COUNT }

internal fun resolveSplit(request: SplitRequest): SplitOutcome = when {
    request.totalMinor <= 0L -> SplitOutcome.Empty
    request.participantIds.isEmpty() -> SplitOutcome.Invalid(SplitProblem.NO_PARTICIPANTS)
    else -> when (request.mode) {
        SplitMode.FULL -> resolveFull(request)
        SplitMode.EQUAL -> resolveEqual(request)
        SplitMode.SHARES -> resolveShares(request)
        SplitMode.EXACT -> resolveExact(request)
    }
}

/** Everyone pays the same whole amount; the odd paisa go to the payer first, then to the others in identity order. */
private fun resolveEqual(request: SplitRequest): SplitOutcome {
    val ids: List<String> = request.participantIds.distinct()
    val base: Long = request.totalMinor / ids.size
    val remainder: Int = (request.totalMinor % ids.size).toInt()
    val carriers: Set<String> = (ids.filter { it == request.payerId } + ids.filter { it != request.payerId }.sorted()).take(remainder).toSet()
    return SplitOutcome.Valid(ids.associateWith { base + if (it in carriers) 1L else 0L })
}

/** The payer covers it and everyone else owes an equal part of the whole amount. */
private fun resolveFull(request: SplitRequest): SplitOutcome {
    val recipients: List<String> = request.participantIds.filter { it != request.payerId }
    if (recipients.isEmpty()) return SplitOutcome.Invalid(SplitProblem.NO_RECIPIENT)
    return SplitOutcome.Valid(SharedSplitMoney.allocate(request.totalMinor, recipients.associateWith { DEFAULT_SHARE_COUNT }))
}

private fun resolveShares(request: SplitRequest): SplitOutcome {
    val counts: Map<String, Int?> = request.participantIds.associateWith { resolveSplitShareCount(request.entryTextById[it].orEmpty()) }
    if (counts.values.any { it == null }) return SplitOutcome.Invalid(SplitProblem.BAD_SHARES)
    val weights: Map<String, Int> = counts.mapNotNull { (id: String, count: Int?) -> count?.takeIf { it > 0 }?.let { id to it } }.toMap()
    if (weights.isEmpty()) return SplitOutcome.Invalid(SplitProblem.NO_SHARES)
    return SplitOutcome.Valid(SharedSplitMoney.allocate(request.totalMinor, weights))
}

private fun resolveExact(request: SplitRequest): SplitOutcome {
    val amounts: Map<String, Long> = request.participantIds.associateWith { SharedSplitMoney.parseMinor(request.entryTextById[it].orEmpty(), request.currencyCode) ?: 0L }
    val assigned: BigInteger = amounts.values.fold(BigInteger.ZERO) { sum: BigInteger, amount: Long -> sum + BigInteger.valueOf(amount) }
    val difference: BigInteger = assigned - BigInteger.valueOf(request.totalMinor)
    return when {
        difference.signum() == 0 -> SplitOutcome.Valid(amounts.filterValues { it > 0L })
        difference.signum() < 0 -> SplitOutcome.Invalid(SplitProblem.UNASSIGNED, difference.negate().toLong())
        else -> SplitOutcome.Invalid(SplitProblem.OVER_ASSIGNED, difference.min(BigInteger.valueOf(Long.MAX_VALUE)).toLong())
    }
}

/** Positive when the others owe you, negative when you owe the payer, zero when your balance does not move. */
internal fun netImpactMinor(totalMinor: Long, payerId: String, ownId: String, sharesMinor: Map<String, Long>): Long =
    (if (payerId == ownId) totalMinor else 0L) - (sharesMinor[ownId] ?: 0L)
