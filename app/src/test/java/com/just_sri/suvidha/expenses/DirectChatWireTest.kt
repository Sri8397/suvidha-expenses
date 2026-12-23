package com.just_sri.suvidha.expenses

import com.just_sri.suvidha.expenses.data.DirectReceiptLevel
import com.just_sri.suvidha.expenses.domain.DirectChatPayload
import com.just_sri.suvidha.expenses.domain.DirectChatWire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectChatWireTest {
    @Test
    fun messageRoundTripsAsPlainTextWithoutTags() {
        val inputPayload: DirectChatPayload.Message = DirectChatPayload.Message("see you at 5")
        val actualContent: String = DirectChatWire.content(inputPayload)
        val actualTags: List<Array<String>> = DirectChatWire.tags(inputPayload)
        assertEquals("see you at 5", actualContent)
        assertTrue(actualTags.isEmpty())
        assertEquals(inputPayload, DirectChatWire.decode(actualContent, actualTags.toTypedArray()))
    }

    @Test
    fun splitRoundTripsThroughItsTagAndKeepsAReadableBody() {
        val inputPayload: DirectChatPayload.Split = DirectChatPayload.Split("Dinner", 20_400L, "INR", isPaidBySender = false)
        val actualContent: String = DirectChatWire.content(inputPayload)
        val actualTags: Array<Array<String>> = DirectChatWire.tags(inputPayload).toTypedArray()
        assertEquals("Dinner · INR 204.00", actualContent)
        assertEquals(inputPayload, DirectChatWire.decode(actualContent, actualTags))
    }

    @Test
    fun nonPayerShareRoundsDownSoBothDevicesAgree() {
        assertEquals(10_200L, DirectChatPayload.Split("Bat", 20_401L, "INR", true).nonPayerShareMinor)
        assertEquals(0L, DirectChatPayload.Split("Gum", 1L, "INR", true).nonPayerShareMinor)
    }

    @Test
    fun decodeRejectsInvalidMessagesAndSplitTags() {
        assertNull(DirectChatWire.decode("  ", emptyArray()))
        assertNull(DirectChatWire.decode("x".repeat(DirectChatWire.MAX_MESSAGE_LENGTH + 1), emptyArray()))
        val invalidTags: List<Array<String>> = listOf(
            arrayOf("suvidha", "split", "Lunch", "100", "INR"),
            arrayOf("suvidha", "split", "Lunch", "abc", "INR", "1"),
            arrayOf("suvidha", "split", "Lunch", "0", "INR", "1"),
            arrayOf("suvidha", "split", "Lunch", "100", "inr", "1"),
            arrayOf("suvidha", "split", "Lunch", "100", "INR", "2"),
            arrayOf("suvidha", "split", " ", "100", "INR", "1"),
        )
        invalidTags.forEach { tag: Array<String> -> assertNull(tag.joinToString("|"), DirectChatWire.decode("Lunch", arrayOf(tag))) }
    }

    @Test
    fun unrelatedTagsAreIgnoredForPlainMessages() {
        val inputTags: Array<Array<String>> = arrayOf(arrayOf("p", "b".repeat(64)), arrayOf("subject", "hi"))
        assertEquals(DirectChatPayload.Message("hello"), DirectChatWire.decode("hello", inputTags))
    }

    @Test
    fun receiptRoundTripsItsLevelAndRumorIds() {
        val inputRumorIds: List<String> = listOf("1".repeat(64), "2".repeat(64))
        val inputPayload: DirectChatPayload.Receipt = DirectChatPayload.Receipt(DirectReceiptLevel.READ, inputRumorIds)
        val actualTags: Array<Array<String>> = DirectChatWire.tags(inputPayload).toTypedArray()
        assertEquals(inputPayload, DirectChatWire.decodeReceipt(actualTags))
    }

    @Test
    fun receiptDropsRumorIdsThatAreNotSixtyFourLowercaseHex() {
        val validRumorId: String = "a".repeat(64)
        val inputRumorIds: List<String> = listOf(validRumorId, "A".repeat(64), "a".repeat(63), "g".repeat(64), "a".repeat(65))
        val actualTags: Array<Array<String>> = DirectChatWire.tags(DirectChatPayload.Receipt(DirectReceiptLevel.DELIVERED, inputRumorIds)).toTypedArray()
        assertEquals(DirectChatPayload.Receipt(DirectReceiptLevel.DELIVERED, listOf(validRumorId)), DirectChatWire.decodeReceipt(actualTags))
    }

    @Test
    fun receiptWithOnlyInvalidRumorIdsIsDropped() {
        val inputTags: Array<Array<String>> = DirectChatWire.tags(DirectChatPayload.Receipt(DirectReceiptLevel.READ, listOf("A".repeat(64)))).toTypedArray()
        assertNull(DirectChatWire.decodeReceipt(inputTags))
    }

    @Test
    fun receiptAcknowledgesAtMostMaxReceiptIds() {
        val inputRumorIds: List<String> = (0 until DirectChatWire.MAX_RECEIPT_IDS + 50).map { index: Int -> index.toString(16).padStart(RUMOR_ID_LENGTH, '0') }
        val inputTags: Array<Array<String>> = DirectChatWire.tags(DirectChatPayload.Receipt(DirectReceiptLevel.READ, inputRumorIds)).toTypedArray()
        val actualReceipt: DirectChatPayload.Receipt? = DirectChatWire.decodeReceipt(inputTags)
        assertEquals(inputRumorIds.take(DirectChatWire.MAX_RECEIPT_IDS), actualReceipt?.rumorIds)
    }

    @Test
    fun receiptWithUnknownLevelOrMissingReceiptTagIsDropped() {
        val inputRumorIdTag: Array<String> = arrayOf("e", "1".repeat(64))
        val unknownLevelTags: Array<Array<String>> = arrayOf(arrayOf(DirectChatWire.TAG_NAME, DirectChatWire.RECEIPT_TYPE, "seen"), inputRumorIdTag)
        assertNull(DirectChatWire.decodeReceipt(unknownLevelTags))
        assertNull(DirectChatWire.decodeReceipt(arrayOf(inputRumorIdTag)))
    }

    @Test
    fun editRoundTripsItsReferenceAndText() {
        val inputPayload: DirectChatPayload.Edit = DirectChatPayload.Edit("1".repeat(RUMOR_ID_LENGTH), "fixed text")
        val actualContent: String = DirectChatWire.content(inputPayload)
        val actualTags: Array<Array<String>> = DirectChatWire.tags(inputPayload).toTypedArray()
        assertEquals("fixed text", actualContent)
        assertEquals(inputPayload, DirectChatWire.decodeChange(actualContent, actualTags))
    }

    @Test
    fun deleteRoundTripsItsReference() {
        val inputPayload: DirectChatPayload.Delete = DirectChatPayload.Delete("2".repeat(RUMOR_ID_LENGTH))
        val actualContent: String = DirectChatWire.content(inputPayload)
        val actualTags: Array<Array<String>> = DirectChatWire.tags(inputPayload).toTypedArray()
        assertEquals("", actualContent)
        assertEquals(inputPayload, DirectChatWire.decodeChange(actualContent, actualTags))
    }

    @Test
    fun changesWithAReferenceThatIsNotSixtyFourLowercaseHexAreDropped() {
        val invalidReferenceIds: List<String> = listOf("A".repeat(RUMOR_ID_LENGTH), "a".repeat(RUMOR_ID_LENGTH - 1), "g".repeat(RUMOR_ID_LENGTH), "")
        val inputPayloads: List<DirectChatPayload> = invalidReferenceIds.flatMap { referenceRumorId: String ->
            listOf(DirectChatPayload.Edit(referenceRumorId, "fixed"), DirectChatPayload.Delete(referenceRumorId))
        }
        inputPayloads.forEach { payload: DirectChatPayload ->
            assertNull(payload.toString(), DirectChatWire.decodeChange(DirectChatWire.content(payload), DirectChatWire.tags(payload).toTypedArray()))
        }
    }

    @Test
    fun editWithBlankOrOversizedTextIsDropped() {
        val inputTags: Array<Array<String>> = arrayOf(arrayOf(DirectChatWire.TAG_NAME, DirectChatWire.EDIT_TYPE, "1".repeat(RUMOR_ID_LENGTH)))
        assertNull(DirectChatWire.decodeChange("   ", inputTags))
        assertNull(DirectChatWire.decodeChange("x".repeat(DirectChatWire.MAX_MESSAGE_LENGTH + 1), inputTags))
    }

    private companion object {
        const val RUMOR_ID_LENGTH: Int = 64
    }

    @Test
    fun aSplitThatNeedsApprovalUsesItsOwnTagSoOlderVersionsReadItAsText() {
        val inputPayload: DirectChatPayload.Split = DirectChatPayload.Split("Dinner", 20_000L, "INR", isPaidBySender = true, needsApproval = true)
        val actualTags: Array<Array<String>> = DirectChatWire.tags(inputPayload).toTypedArray()
        assertEquals("ask", actualTags.single()[1])
        assertEquals(inputPayload, DirectChatWire.decode(DirectChatWire.content(inputPayload), actualTags))
        val olderView: DirectChatPayload? = DirectChatWire.decode("Dinner · INR 200.00", emptyArray())
        assertEquals(DirectChatPayload.Message("Dinner · INR 200.00"), olderView)
    }

    @Test
    fun theOlderSplitTagStillCountsAtOnce() {
        val inputTags: Array<Array<String>> = arrayOf(arrayOf("suvidha", "split", "Dinner", "20000", "INR", "1"))
        assertEquals(DirectChatPayload.Split("Dinner", 20_000L, "INR", isPaidBySender = true, needsApproval = false), DirectChatWire.decode("Dinner", inputTags))
    }

    @Test
    fun settlementRoundTripsAndOlderVersionsStillSeeReadableText() {
        val inputPayload: DirectChatPayload.Settlement = DirectChatPayload.Settlement("UPI settlement", 5_000L, "INR")
        val actualContent: String = DirectChatWire.content(inputPayload)
        val actualTags: Array<Array<String>> = DirectChatWire.tags(inputPayload).toTypedArray()
        assertEquals("UPI settlement · INR 50.00", actualContent)
        assertEquals(inputPayload, DirectChatWire.decode(actualContent, actualTags))
        assertEquals(DirectChatPayload.Message("UPI settlement · INR 50.00"), DirectChatWire.decode(actualContent, emptyArray()))
    }

    @Test
    fun settlementAmountMustStillFitAsADoubledSplit() {
        val tooBig: Array<Array<String>> = arrayOf(arrayOf("suvidha", "settle", "UPI settlement", (DirectChatWire.MAX_AMOUNT_MINOR / 2 + 1).toString(), "INR"))
        val negative: Array<Array<String>> = arrayOf(arrayOf("suvidha", "settle", "UPI settlement", "0", "INR"))
        assertNull(DirectChatWire.decode("", tooBig))
        assertNull(DirectChatWire.decode("", negative))
    }

    @Test
    fun answersRoundTripThroughTheChangeTag() {
        val rumorId: String = "a".repeat(64)
        listOf(true, false).forEach { isApproved: Boolean ->
            val inputPayload: DirectChatPayload.Answer = DirectChatPayload.Answer(rumorId, isApproved)
            val actualTags: Array<Array<String>> = DirectChatWire.tags(inputPayload).toTypedArray()
            assertEquals(inputPayload, DirectChatWire.decodeChange("", actualTags))
        }
        assertNull(DirectChatWire.decodeChange("", arrayOf(arrayOf("suvidha", "approve", "not-a-rumor-id"))))
    }
}
