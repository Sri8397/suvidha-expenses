package com.just_sri.suvidha.expenses.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SplitShareTest {
    private fun roundTrip(split: DirectChatPayload.Split): DirectChatPayload? =
        DirectChatWire.decode(DirectChatWire.content(split), DirectChatWire.tags(split).toTypedArray())

    @Test
    fun customShareSurvivesTheWire() {
        val inputSplit = DirectChatPayload.Split("Dinner", 50_000L, "INR", true, needsApproval = true, shareMinor = 30_000L)
        assertEquals(inputSplit, roundTrip(inputSplit))
    }

    @Test
    fun evenSplitKeepsTheOldTag() {
        val inputSplit = DirectChatPayload.Split("Dinner", 50_001L, "INR", false, needsApproval = true)
        assertEquals(DirectChatWire.ASK_TYPE, DirectChatWire.tags(inputSplit).single()[1])
        assertEquals(25_000L, inputSplit.nonPayerShareMinor)
    }

    @Test
    fun shareAboveTheTotalIsNotCounted() {
        val inputTags: Array<Array<String>> = arrayOf(arrayOf(DirectChatWire.TAG_NAME, DirectChatWire.SHARE_TYPE, "Dinner", "100", "INR", "1", "101"))
        assertNull(DirectChatWire.decode("", inputTags))
    }

    @Test
    fun categoryComesFromTheName() {
        assertEquals("food", splitCategory("Team Dinner"))
        assertEquals("travel", splitCategory("cab, airport"))
        assertEquals("", splitCategory("Birthday"))
    }
}
