package com.just_sri.suvidha.expenses.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ExpenseSplitTest {
    private fun request(total: Long, mode: SplitMode, ids: List<String>, entries: Map<String, String> = emptyMap(), payer: String = "me"): SplitRequest =
        SplitRequest(total, mode, payer, ids, entries, "INR")

    @Test
    fun equalSplitGivesTheOddPaisaToTheFirstIdentity() {
        val inputRequest: SplitRequest = request(10_000L, SplitMode.EQUAL, listOf("c", "a", "b"))
        val actualOutcome: SplitOutcome = resolveSplit(inputRequest)
        val expectedShares: Map<String, Long> = mapOf("a" to 3334L, "b" to 3333L, "c" to 3333L)
        assertEquals(SplitOutcome.Valid(expectedShares), actualOutcome)
    }

    @Test
    fun payerCarriesTheOddPaisaOfAnEqualSplit() {
        val inputRequest: SplitRequest = request(10_001L, SplitMode.EQUAL, listOf("aman", "me"))
        val actualOutcome: SplitOutcome = resolveSplit(inputRequest)
        assertEquals(SplitOutcome.Valid(mapOf("aman" to 5_000L, "me" to 5_001L)), actualOutcome)
    }

    @Test
    fun equalSplitSharesAlwaysAddUpToTheTotal() {
        val actualOutcome: SplitOutcome.Valid = resolveSplit(request(10_002L, SplitMode.EQUAL, listOf("me", "a", "b", "c"))) as SplitOutcome.Valid
        assertEquals(10_002L, actualOutcome.sharesMinor.values.sum())
        assertEquals(listOf(2_501L, 2_501L, 2_500L, 2_500L), listOf("me", "a", "b", "c").map { actualOutcome.sharesMinor.getValue(it) })
    }

    @Test
    fun noAmountIsEmpty() {
        val actualOutcome: SplitOutcome = resolveSplit(request(0L, SplitMode.EQUAL, listOf("me", "a")))
        assertEquals(SplitOutcome.Empty, actualOutcome)
    }

    @Test
    fun noParticipantsIsInvalid() {
        val actualOutcome: SplitOutcome = resolveSplit(request(100L, SplitMode.EQUAL, emptyList()))
        assertEquals(SplitOutcome.Invalid(SplitProblem.NO_PARTICIPANTS), actualOutcome)
    }

    @Test
    fun fullAmountLeavesThePayerWithNothing() {
        val actualOutcome: SplitOutcome = resolveSplit(request(50_000L, SplitMode.FULL, listOf("me", "aman")))
        assertEquals(SplitOutcome.Valid(mapOf("aman" to 50_000L)), actualOutcome)
    }

    @Test
    fun fullAmountNeedsSomeoneBesidesThePayer() {
        val actualOutcome: SplitOutcome = resolveSplit(request(50_000L, SplitMode.FULL, listOf("me")))
        assertEquals(SplitOutcome.Invalid(SplitProblem.NO_RECIPIENT), actualOutcome)
    }

    @Test
    fun exactSharesMustAddUpToTheTotal() {
        val inputEntries: Map<String, String> = mapOf("me" to "100", "aman" to "150.50")
        val actualOutcome: SplitOutcome = resolveSplit(request(25_050L, SplitMode.EXACT, listOf("me", "aman"), inputEntries))
        assertEquals(SplitOutcome.Valid(mapOf("me" to 10_000L, "aman" to 15_050L)), actualOutcome)
    }

    @Test
    fun exactSharesReportWhatIsLeftToAssign() {
        val inputEntries: Map<String, String> = mapOf("me" to "100", "aman" to "")
        val actualOutcome: SplitOutcome = resolveSplit(request(25_000L, SplitMode.EXACT, listOf("me", "aman"), inputEntries))
        assertEquals(SplitOutcome.Invalid(SplitProblem.UNASSIGNED, 15_000L), actualOutcome)
    }

    @Test
    fun exactSharesReportWhatIsOverTheTotal() {
        val inputEntries: Map<String, String> = mapOf("me" to "200", "aman" to "100")
        val actualOutcome: SplitOutcome = resolveSplit(request(25_000L, SplitMode.EXACT, listOf("me", "aman"), inputEntries))
        assertEquals(SplitOutcome.Invalid(SplitProblem.OVER_ASSIGNED, 5_000L), actualOutcome)
    }

    @Test
    fun sharesDefaultToOneEachAndSkipZero() {
        val inputEntries: Map<String, String> = mapOf("me" to "2", "aman" to "", "riya" to "0")
        val actualOutcome: SplitOutcome = resolveSplit(request(30_000L, SplitMode.SHARES, listOf("me", "aman", "riya"), inputEntries))
        assertEquals(SplitOutcome.Valid(mapOf("aman" to 10_000L, "me" to 20_000L)), actualOutcome)
    }

    @Test
    fun sharesNeedAtLeastOnePerson() {
        val inputEntries: Map<String, String> = mapOf("me" to "0", "aman" to "0")
        val actualOutcome: SplitOutcome = resolveSplit(request(30_000L, SplitMode.SHARES, listOf("me", "aman"), inputEntries))
        assertEquals(SplitOutcome.Invalid(SplitProblem.NO_SHARES), actualOutcome)
    }

    @Test
    fun sharesAboveTheLimitAreRejected() {
        val inputEntries: Map<String, String> = mapOf("me" to "10001")
        val actualOutcome: SplitOutcome = resolveSplit(request(30_000L, SplitMode.SHARES, listOf("me", "aman"), inputEntries))
        assertEquals(SplitOutcome.Invalid(SplitProblem.BAD_SHARES), actualOutcome)
    }

    @Test
    fun netImpactIsWhatOthersOweWhenYouPaid() {
        val actualNet: Long = netImpactMinor(50_000L, "me", "me", mapOf("me" to 25_000L, "aman" to 25_000L))
        assertEquals(25_000L, actualNet)
    }

    @Test
    fun netImpactIsNegativeWhenSomeoneElsePaid() {
        val actualNet: Long = netImpactMinor(50_000L, "aman", "me", mapOf("me" to 25_000L, "aman" to 25_000L))
        assertEquals(-25_000L, actualNet)
    }
}
