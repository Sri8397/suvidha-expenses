package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.domain.RecentTransaction
import com.just_sri.suvidha.expenses.domain.TransactionKind
import com.just_sri.suvidha.expenses.ui.screens.SearchFilter
import com.just_sri.suvidha.expenses.ui.screens.matchingSettings
import com.just_sri.suvidha.expenses.ui.screens.matchingTransactions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchResultsTest {
    private fun entry(kind: TransactionKind, title: String): RecentTransaction = RecentTransaction(kind, title, "Food", 80.0, "INR", false, 0L, "home")

    @Test
    fun aFilterKeepsOnlyItsKindThatMatches() {
        val inputAll: List<RecentTransaction> = listOf(entry(TransactionKind.SPEND, "Chai"), entry(TransactionKind.EARN, "Chai stall"), entry(TransactionKind.SPLIT, "Dinner"))
        val actualEntries: List<RecentTransaction> = matchingTransactions(inputAll, "chai", SearchFilter.SPENDING)
        assertEquals(listOf("Chai"), actualEntries.map { it.title })
        assertTrue(matchingTransactions(inputAll, "", SearchFilter.SETTINGS).isEmpty())
    }

    @Test
    fun settingsAreFoundByOtherWords() {
        assertEquals(listOf("Spend limit"), matchingSettings("budget", SearchFilter.ALL).map { it.title })
        assertTrue(matchingSettings("budget", SearchFilter.BILLS).isEmpty())
    }
}
