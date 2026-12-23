package com.just_sri.suvidha.expenses.backup

import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import com.just_sri.suvidha.expenses.data.DirectReceiptLevel
import com.just_sri.suvidha.expenses.data.DirectSyncState
import com.just_sri.suvidha.expenses.data.Friend
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val INPUT_FRIEND_ID: String = "friend-1"
private const val INPUT_CREATED_AT_MILLIS: Long = 1_762_300_000_000L
private const val INPUT_RUMOR_ID: String = "rumor-known"

class DirectMessageBackupTest {
    private val inputFriend: Friend = Friend(INPUT_FRIEND_ID, "Asha", INPUT_CREATED_AT_MILLIS, "+911234567890", "contact-1")

    private val inputFullMessage: DirectMessageEntity = DirectMessageEntity(
        id = "msg-full",
        friendId = INPUT_FRIEND_ID,
        isOutgoing = false,
        kind = DirectMessageKind.SPLIT,
        text = "Dinner",
        amountMinor = 12_345L,
        currencyCode = "INR",
        isPaidBySender = true,
        createdAtMillis = INPUT_CREATED_AT_MILLIS,
        syncState = DirectSyncState.RECEIVED,
        wrapEventJson = "{\"kind\":1059}",
        rumorId = "rumor-full",
        selfWrapEventJson = "{\"kind\":1059,\"self\":true}",
        isSeen = true,
        receiptSent = DirectReceiptLevel.READ,
    )

    private fun snapshotWith(inputMessages: List<DirectMessageEntity>): AppBackupSnapshot = AppBackupSnapshot(
        createdAtMillis = INPUT_CREATED_AT_MILLIS,
        expenses = emptyList(),
        friends = listOf(inputFriend),
        splits = emptyList(),
        groups = emptyList(),
        members = emptyList(),
        events = emptyList(),
        directMessages = inputMessages,
    )

    private fun messageWith(
        inputId: String,
        inputIsOutgoing: Boolean,
        inputSyncState: String,
        inputRumorId: String?,
        inputFriendId: String = INPUT_FRIEND_ID,
    ): DirectMessageEntity = DirectMessageEntity(
        id = inputId,
        friendId = inputFriendId,
        isOutgoing = inputIsOutgoing,
        kind = DirectMessageKind.MESSAGE,
        text = "hi $inputId",
        amountMinor = 0L,
        currencyCode = "",
        isPaidBySender = inputIsOutgoing,
        createdAtMillis = INPUT_CREATED_AT_MILLIS,
        syncState = inputSyncState,
        rumorId = inputRumorId,
    )

    @Test
    fun directMessageFieldsSurviveEncodeAndDecode() {
        val inputSnapshot: AppBackupSnapshot = snapshotWith(listOf(inputFullMessage))
        val actualSnapshot: AppBackupSnapshot = BackupJsonCodec.decode(BackupJsonCodec.encode(inputSnapshot))
        assertEquals(listOf(inputFullMessage), actualSnapshot.directMessages)
    }

    @Test
    fun backupWithoutDirectMessagesKeyDecodesToEmptyList() {
        val inputEncoded: ByteArray = BackupJsonCodec.encode(snapshotWith(listOf(inputFullMessage)))
        val mockOlderJson: JSONObject = JSONObject(inputEncoded.toString(Charsets.UTF_8))
        mockOlderJson.remove("directMessages")
        val actualSnapshot: AppBackupSnapshot = BackupJsonCodec.decode(mockOlderJson.toString().toByteArray(Charsets.UTF_8))
        assertEquals(emptyList<DirectMessageEntity>(), actualSnapshot.directMessages)
    }

    @Test
    fun restoreKeepsOnlyMessagesOfExistingFriends() {
        val inputKnownFriend: DirectMessageEntity = messageWith("m-known", true, DirectSyncState.SENT, "rumor-a")
        val inputOrphan: DirectMessageEntity = messageWith("m-orphan", false, DirectSyncState.RECEIVED, "rumor-b", "missing-friend")
        val actualMessages: List<DirectMessageEntity> = DirectMessageRestorePolicy.selectRestorable(
            listOf(inputKnownFriend, inputOrphan), setOf(INPUT_FRIEND_ID), emptySet(),
        )
        assertEquals(listOf(inputKnownFriend), actualMessages)
    }

    @Test
    fun restoreSkipsRumorIdsAlreadyOnDeviceAndDuplicatesInBackup() {
        val inputKnown: DirectMessageEntity = messageWith("m-1", false, DirectSyncState.RECEIVED, INPUT_RUMOR_ID)
        val inputDuplicateRumor: DirectMessageEntity = messageWith("m-2", false, DirectSyncState.RECEIVED, "rumor-dup")
        val inputSecondCopy: DirectMessageEntity = messageWith("m-3", false, DirectSyncState.RECEIVED, "rumor-dup")
        val inputNoRumor: DirectMessageEntity = messageWith("m-4", false, DirectSyncState.RECEIVED, null)
        val actualMessages: List<DirectMessageEntity> = DirectMessageRestorePolicy.selectRestorable(
            listOf(inputKnown, inputDuplicateRumor, inputSecondCopy, inputNoRumor),
            setOf(INPUT_FRIEND_ID),
            setOf(INPUT_RUMOR_ID),
        )
        assertEquals(listOf("m-2", "m-4"), actualMessages.map { it.id }.sorted())
    }

    @Test
    fun restoreMarksInterruptedOutgoingSendsAsFailedWithoutTouchingOthers() {
        val inputPending: DirectMessageEntity = messageWith("m-pending", true, DirectSyncState.PENDING, "rumor-p")
        val inputFailed: DirectMessageEntity = messageWith("m-failed", true, DirectSyncState.FAILED, "rumor-f")
        val inputSent: DirectMessageEntity = messageWith("m-sent", true, DirectSyncState.SENT, "rumor-s")
        val inputDelivered: DirectMessageEntity = messageWith("m-delivered", true, DirectSyncState.DELIVERED, "rumor-d")
        val inputIncomingPending: DirectMessageEntity = messageWith("m-in", false, DirectSyncState.PENDING, "rumor-i")
        val actualMessages: Map<String, String> = DirectMessageRestorePolicy.selectRestorable(
            listOf(inputPending, inputFailed, inputSent, inputDelivered, inputIncomingPending),
            setOf(INPUT_FRIEND_ID),
            emptySet(),
        ).associate { it.id to it.syncState }
        assertEquals(
            mapOf(
                "m-pending" to DirectSyncState.FAILED,
                "m-failed" to DirectSyncState.FAILED,
                "m-sent" to DirectSyncState.SENT,
                "m-delivered" to DirectSyncState.DELIVERED,
                "m-in" to DirectSyncState.PENDING,
            ),
            actualMessages,
        )
    }

    @Test
    fun restoredMessagesKeepReceiptAndSeenFlags() {
        val inputIncoming: DirectMessageEntity = inputFullMessage.copy(id = "m-receipt", rumorId = "rumor-receipt")
        val actualMessages: List<DirectMessageEntity> = DirectMessageRestorePolicy.selectRestorable(
            listOf(inputIncoming), setOf(INPUT_FRIEND_ID), emptySet(),
        )
        assertTrue(actualMessages.single().isSeen)
        assertEquals(DirectReceiptLevel.READ, actualMessages.single().receiptSent)
    }
}
