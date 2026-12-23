package com.just_sri.suvidha.expenses

import com.just_sri.suvidha.expenses.domain.Fuzzy
import org.junit.Assert.*
import org.junit.Test

class FuzzyTest {
    @Test
    fun matchesCharactersInOrderIgnoringCase() {
        assertNotNull(Fuzzy.score("sri", "Srikant"))
        assertNotNull(Fuzzy.score("rkt", "Srikant"))
        assertNotNull(Fuzzy.score("ska", "Srikant"))
        assertNull(Fuzzy.score("xyz", "Srikant"))
        assertNull(Fuzzy.score("tk", "Srikant"))
    }

    @Test
    fun emptyQueryMatchesEverything() {
        assertEquals(0, Fuzzy.score("  ", "Anything"))
    }

    @Test
    fun substringBeatsScatteredMatch() {
        val exact = Fuzzy.score("goa", "Goa trip")!!
        val scattered = Fuzzy.score("goa", "Gardens of Asia")!!
        assertTrue(exact > scattered)
    }

    @Test
    fun earlierSubstringRanksHigher() {
        assertTrue(Fuzzy.score("ro", "Rohan")!! > Fuzzy.score("ro", "Priya Rohan")!!)
    }

    @Test
    fun rankSortsBestFirstAndDropsNonMatches() {
        val names = listOf("Priya", "Rahul", "Ravi", "Goa trip")
        assertEquals(listOf("Rahul", "Ravi", "Priya"), Fuzzy.rank("ra", names) { it })
        assertEquals(listOf("Goa trip"), Fuzzy.rank("gt", names) { it })
    }
}
