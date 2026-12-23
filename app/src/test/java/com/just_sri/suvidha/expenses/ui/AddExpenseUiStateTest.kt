package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.domain.SplitMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddExpenseUiStateTest {
    private val friendContext = AddExpenseContext(
        AddExpenseKind.FRIEND, "With Aman", "me", listOf(ExpensePerson("aman", "Aman")), "INR", emptyList(), emptyList(), 100,
    )
    private val groupContext = AddExpenseContext(
        AddExpenseKind.GROUP, "With Goa trip", "me", listOf(ExpensePerson("aman", "Aman"), ExpensePerson("riya", "Riya")), "INR", emptyList(), emptyList(), 200,
    )
    private val personalContext = AddExpenseContext(
        AddExpenseKind.PERSONAL, "Add expense", "me", emptyList(), "INR", listOf("Food", "Travel"), listOf("Salary"), 200,
    )

    private fun inputs(
        amount: String = "500", mode: SplitMode = SplitMode.EQUAL, payer: String = "me", entries: Map<String, String> = emptyMap(),
        excluded: Set<String> = emptySet(), isBusy: Boolean = false, isEarn: Boolean = false, category: String = "",
    ): AddExpenseInputs = AddExpenseInputs(amount, "", isEarn, category, payer, mode, entries, excluded, isBusy)

    @Test
    fun fullAmountPaidByYouShowsWhatTheMemberOwes() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(groupContext, inputs(mode = SplitMode.FULL, excluded = setOf("riya")))
        assertEquals("Aman owes you ₹500", actualState.summaryText)
        assertEquals(SummaryTone.OWED, actualState.summaryTone)
        assertTrue(actualState.canSave)
    }

    @Test
    fun equalSplitPaidByTheFriendShowsWhatYouOwe() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(friendContext, inputs(payer = "aman"))
        assertEquals("You owe Aman ₹250", actualState.summaryText)
        assertEquals(SummaryTone.OWE, actualState.summaryTone)
    }

    @Test
    fun payerCarriesTheOddPaisaInTheSummary() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(friendContext, inputs(amount = "100.01"))
        assertEquals("Aman owes you ₹50", actualState.summaryText)
    }

    @Test
    fun noAmountCannotBeSaved() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(friendContext, inputs(amount = ""))
        assertEquals("Enter a total bill to preview shares.", actualState.summaryText)
        assertFalse(actualState.canSave)
    }

    @Test
    fun exactSharesReportWhatIsLeftToAssign() {
        val inputEntries: Map<String, String> = mapOf("me" to "200")
        val actualState: AddExpenseUiState = buildAddExpenseUiState(groupContext, inputs(mode = SplitMode.EXACT, entries = inputEntries, excluded = setOf("riya")))
        assertEquals("₹300 left to assign", actualState.summaryText)
        assertEquals(SummaryTone.ERROR, actualState.summaryTone)
        assertFalse(actualState.canSave)
    }

    @Test
    fun busySheetCannotBeSavedAgain() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(friendContext, inputs(isBusy = true))
        assertFalse(actualState.canSave)
    }

    @Test
    fun friendSheetOffersEveryModeForBothPeople() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(friendContext, inputs())
        assertEquals(listOf("You", "Aman"), actualState.payerChips.map { it.label })
        assertEquals(listOf("Equal", "Full amount", "Exact ₹", "Shares"), actualState.modeChips.map { it.label })
        assertEquals(listOf("You", "Aman"), actualState.members.map { it.name })
        assertTrue(actualState.members.all { it.canToggle })
    }

    @Test
    fun groupSheetOffersFourModesAndListsEveryoneForExact() {
        val equalState: AddExpenseUiState = buildAddExpenseUiState(groupContext, inputs())
        val exactState: AddExpenseUiState = buildAddExpenseUiState(groupContext, inputs(mode = SplitMode.EXACT))
        assertEquals(listOf("Equal", "Full amount", "Exact ₹", "Shares"), equalState.modeChips.map { it.label })
        assertEquals(listOf("You", "Aman", "Riya"), exactState.members.map { it.name })
        assertEquals("₹", exactState.members.first().entryPrefix)
    }

    @Test
    fun groupSplitCountsPeopleWhoOweYou() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(groupContext, inputs(amount = "900"))
        assertEquals("2 people owe you ₹600", actualState.summaryText)
        assertTrue(actualState.payerChips.isEmpty())
            }

    @Test
    fun leavingYourselfOutMakesOthersOweTheWholeAmount() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(groupContext, inputs(amount = "900", excluded = setOf("me")))
        assertEquals("2 people owe you ₹900", actualState.summaryText)
    }

    @Test
    fun groupWithNobodyChosenIsInvalid() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(groupContext, inputs(excluded = setOf("me", "aman", "riya")))
        assertEquals("Choose who shares this", actualState.summaryText)
        assertFalse(actualState.canSave)
    }

    @Test
    fun yourOwnSharesAloneOweNothing() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(groupContext, inputs(excluded = setOf("aman", "riya")))
        assertEquals("No change to your balance", actualState.summaryText)
        assertFalse(actualState.canSave)
    }

    @Test
    fun personalExpenseUsesSpendCategoriesAndFallsBackToTheFirst() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(personalContext, inputs(category = "Gone"))
        assertEquals(listOf("Food", "Travel"), actualState.categoryChips.map { it.label })
        assertEquals(listOf(true, false), actualState.categoryChips.map { it.isSelected })
        assertTrue(actualState.modeChips.isEmpty())
    }

    @Test
    fun personalIncomeSwitchesCategoriesAndHeading() {
        val actualState: AddExpenseUiState = buildAddExpenseUiState(personalContext, inputs(isEarn = true))
        assertEquals("Money earned", actualState.heading)
        assertEquals(listOf("Salary"), actualState.categoryChips.map { it.label })
    }
}
