package com.just_sri.suvidha.expenses.domain

import com.just_sri.suvidha.expenses.data.DirectMessageAction
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import com.just_sri.suvidha.expenses.data.DirectSyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectChatProjectionTest {
    private val friendId: String = "friend-1"
    private val rumorIdOne: String = "1".repeat(64)
    private val rumorIdTwo: String = "2".repeat(64)
    private val originalCreatedAtMillis: Long = 1_000L
    private val editCreatedAtMillis: Long = 2_000L

    @Test
    fun latestEditTextWinsAndMarksTheEntryEdited() {
        val inputRows: List<DirectMessageEntity> = listOf(
            message("orig", rumorIdOne),
            editRow("edit-2", rumorIdOne, "second", 3_000L),
            editRow("edit-1", rumorIdOne, "first", editCreatedAtMillis),
        )
        val actualEntry: DirectChatEntry = DirectChatProjection.entries(inputRows).single()
        assertEquals("second", actualEntry.text)
        assertTrue(actualEntry.isEdited)
        assertFalse(actualEntry.isDeleted)
    }

    @Test
    fun editsWithTheSameTimeTieBreakByIdSoEveryDeviceAgrees() {
        val inputRows: List<DirectMessageEntity> = listOf(
            message("orig", rumorIdOne),
            editRow("edit-b", rumorIdOne, "from b", editCreatedAtMillis),
            editRow("edit-a", rumorIdOne, "from a", editCreatedAtMillis),
        )
        val actualEntry: DirectChatEntry = DirectChatProjection.entries(inputRows).single()
        assertEquals("from b", actualEntry.text)
        assertEquals("edit-b", actualEntry.delivery.id)
    }

    @Test
    fun deleteHidesTheTextAndBeatsEditsRegardlessOfTime() {
        val inputRows: List<DirectMessageEntity> = listOf(
            message("orig", rumorIdOne, text = "hi"),
            editRow("edit-1", rumorIdOne, "changed", 3_000L),
            deleteRow("delete-1", rumorIdOne, 2_000L),
        )
        val actualEntry: DirectChatEntry = DirectChatProjection.entries(inputRows).single()
        assertEquals("", actualEntry.text)
        assertTrue(actualEntry.isDeleted)
        assertEquals("delete-1", actualEntry.delivery.id)
    }

    @Test
    fun editFromTheFriendToMyMessageIsIgnored() {
        val inputRows: List<DirectMessageEntity> = listOf(
            message("orig", rumorIdOne, text = "hi"),
            editRow("edit-in", rumorIdOne, "hacked", editCreatedAtMillis, isOutgoing = false),
        )
        val actualEntry: DirectChatEntry = DirectChatProjection.entries(inputRows).single()
        assertEquals("hi", actualEntry.text)
        assertFalse(actualEntry.isEdited)
        assertEquals("orig", actualEntry.delivery.id)
    }

    @Test
    fun deleteFromTheFriendToMyMessageIsIgnored() {
        val inputRows: List<DirectMessageEntity> = listOf(
            message("orig", rumorIdOne, text = "hi"),
            deleteRow("delete-in", rumorIdOne, editCreatedAtMillis, isOutgoing = false),
        )
        val actualEntry: DirectChatEntry = DirectChatProjection.entries(inputRows).single()
        assertFalse(actualEntry.isDeleted)
        assertEquals("hi", actualEntry.text)
    }

    @Test
    fun changeWhoseOriginalHasNotArrivedYieldsNoEntryUntilItDoes() {
        val inputChange: DirectMessageEntity = editRow("edit-1", rumorIdOne, "later", editCreatedAtMillis)
        assertTrue(DirectChatProjection.entries(listOf(inputChange)).isEmpty())
        assertTrue(DirectChatProjection.active(listOf(inputChange)).isEmpty())
        val actualEntry: DirectChatEntry = DirectChatProjection.entries(listOf(inputChange, message("orig", rumorIdOne))).single()
        assertEquals("later", actualEntry.text)
    }

    @Test
    fun splitIgnoresEditsButCanBeDeleted() {
        val inputSplit: DirectMessageEntity = message("split", rumorIdOne, text = "Dinner", kind = DirectMessageKind.SPLIT)
        val actualEdited: DirectChatEntry = DirectChatProjection.entries(listOf(inputSplit, editRow("edit-1", rumorIdOne, "Lunch", editCreatedAtMillis))).single()
        assertEquals("Dinner", actualEdited.text)
        assertFalse(actualEdited.isEdited)
        val actualDeleted: DirectChatEntry = DirectChatProjection.entries(listOf(inputSplit, deleteRow("delete-1", rumorIdOne, editCreatedAtMillis))).single()
        assertTrue(actualDeleted.isDeleted)
    }

    @Test
    fun activeDropsDeletedEntriesAndShowsTheNewestText() {
        val inputRows: List<DirectMessageEntity> = listOf(
            message("kept", rumorIdOne, text = "hi"),
            editRow("edit-kept", rumorIdOne, "new text", editCreatedAtMillis),
            message("gone", rumorIdTwo, text = "bye"),
            deleteRow("delete-gone", rumorIdTwo, editCreatedAtMillis),
        )
        val actualActive: List<DirectMessageEntity> = DirectChatProjection.active(inputRows)
        assertEquals(listOf("kept"), actualActive.map { it.id })
        assertEquals("new text", actualActive.single().text)
    }

    @Test
    fun canEditUntilTheEditWindowClosesForOwnTextMessages() {
        val inputEntry: DirectChatEntry = entryOf(message("orig", rumorIdOne, createdAtMillis = originalCreatedAtMillis))
        val inputWindowEnd: Long = originalCreatedAtMillis + DirectChatProjection.EDIT_WINDOW_MILLIS
        assertTrue(DirectChatProjection.canEdit(inputEntry, inputWindowEnd))
        assertFalse(DirectChatProjection.canEdit(inputEntry, inputWindowEnd + 1L))
    }

    @Test
    fun cannotEditSplitsIncomingMessagesOrDeletedMessages() {
        val inputNowMillis: Long = originalCreatedAtMillis + 1L
        val inputSplit: DirectChatEntry = entryOf(message("split", rumorIdOne, kind = DirectMessageKind.SPLIT))
        val inputIncoming: DirectChatEntry = entryOf(message("incoming", rumorIdOne, isOutgoing = false))
        val inputDeleted: DirectChatEntry = DirectChatProjection.entries(listOf(message("gone", rumorIdOne), deleteRow("delete-1", rumorIdOne, editCreatedAtMillis))).single()
        assertFalse(DirectChatProjection.canEdit(inputSplit, inputNowMillis))
        assertFalse(DirectChatProjection.canEdit(inputIncoming, inputNowMillis))
        assertFalse(DirectChatProjection.canEdit(inputDeleted, inputNowMillis))
    }

    @Test
    fun deliveryPointsAtTheLatestChangeOrTheOriginalWhenThereIsNone() {
        val inputRows: List<DirectMessageEntity> = listOf(
            message("orig", rumorIdOne),
            editRow("edit-1", rumorIdOne, "a", 2_000L),
            editRow("edit-2", rumorIdOne, "b", 3_000L),
            message("untouched", rumorIdTwo),
        )
        val actualEntries: Map<String, DirectChatEntry> = DirectChatProjection.entries(inputRows).associateBy { it.original.id }
        assertEquals("edit-2", actualEntries.getValue("orig").delivery.id)
        assertEquals("untouched", actualEntries.getValue("untouched").delivery.id)
    }

    private fun entryOf(original: DirectMessageEntity): DirectChatEntry = DirectChatProjection.entries(listOf(original)).single()

    private fun message(
        id: String,
        rumorId: String,
        text: String = "hi",
        kind: String = DirectMessageKind.MESSAGE,
        isOutgoing: Boolean = true,
        createdAtMillis: Long = originalCreatedAtMillis,
    ): DirectMessageEntity = DirectMessageEntity(
        id = id, friendId = friendId, isOutgoing = isOutgoing, kind = kind, text = text, amountMinor = 0L,
        currencyCode = "", isPaidBySender = true, createdAtMillis = createdAtMillis, syncState = DirectSyncState.SENT, rumorId = rumorId,
    )

    private fun editRow(
        id: String,
        referenceRumorId: String,
        text: String,
        createdAtMillis: Long,
        isOutgoing: Boolean = true,
    ): DirectMessageEntity = changeRow(id, referenceRumorId, DirectMessageAction.EDIT, text, createdAtMillis, isOutgoing)

    private fun deleteRow(
        id: String,
        referenceRumorId: String,
        createdAtMillis: Long,
        isOutgoing: Boolean = true,
    ): DirectMessageEntity = changeRow(id, referenceRumorId, DirectMessageAction.DELETE, "", createdAtMillis, isOutgoing)

    private fun changeRow(
        id: String,
        referenceRumorId: String,
        action: String,
        text: String,
        createdAtMillis: Long,
        isOutgoing: Boolean,
    ): DirectMessageEntity = DirectMessageEntity(
        id = id, friendId = friendId, isOutgoing = isOutgoing, kind = DirectMessageKind.MESSAGE, text = text, amountMinor = 0L,
        currencyCode = "", isPaidBySender = true, createdAtMillis = createdAtMillis, syncState = DirectSyncState.PENDING,
        action = action, referenceRumorId = referenceRumorId,
    )
}
