package com.just_sri.suvidha.expenses.service

import com.just_sri.suvidha.expenses.data.DirectChatRepository
import com.just_sri.suvidha.expenses.data.DirectMessageAction
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import com.just_sri.suvidha.expenses.data.DirectReceiptLevel
import com.just_sri.suvidha.expenses.data.DirectSyncState
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.domain.DirectChatPayload
import com.just_sri.suvidha.expenses.domain.DirectChatProjection
import com.just_sri.suvidha.expenses.domain.DirectChatWire
import com.just_sri.suvidha.expenses.engine.ExecutionResult
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectChatServiceTest {
    private val peerId: String = "b".repeat(64)
    private val strangerId: String = "c".repeat(64)
    private val ownId: String = "a".repeat(64)
    private val rumorIdOne: String = "1".repeat(64)
    private val rumorIdTwo: String = "2".repeat(64)
    private val repository: FakeDirectChatRepository = FakeDirectChatRepository()
    private var nextId: Int = 0
    private val service: DirectChatService = DirectChatService(readYaml(), repository, { 42_000L }, { "message-${nextId++}" })
    private val inbox: DirectChatInbox = DirectChatInbox(repository)

    init {
        repository.friends["friend-1"] = Friend("friend-1", "Asha", 0L)
        repository.friends["friend-2"] = Friend("friend-2", "No Identity", 0L)
        repository.publicIds["friend-1"] = peerId
    }

    @Test
    fun loadsBothRulesAndFailsClosedForUnregisteredNames() {
        listOf("send_direct_message", "add_direct_split", "retry_direct_message", "mark_direct_chat_seen", "edit_direct_message", "delete_direct_message", "request_direct_settlement", "answer_direct_settlement").forEach { ruleId: String -> assertNotNull(service.getRule(ruleId)) }
        assertTrue(runCatching { DirectChatService(readYaml().replace("friend_has_public_id", "unregistered"), repository) }.isFailure)
        assertTrue(runCatching { DirectChatService(readYaml().replace("persist_direct_split", "unregistered"), repository) }.isFailure)
    }

    @Test
    fun sendQueuesTrimmedMessageAsPendingOutgoing() = runBlocking {
        val inputMessage: DirectChatRuleInput = DirectChatRuleInput(friendId = "friend-1", text = "  hello  ")
        val actualResult: ExecutionResult = service.executeRule("send_direct_message", inputMessage)
        assertTrue(actualResult.toString(), actualResult is ExecutionResult.Success)
        val actualMessage: DirectMessageEntity = repository.messages.values.single()
        assertEquals("hello", actualMessage.text)
        assertTrue(actualMessage.isOutgoing)
        assertEquals(DirectSyncState.PENDING, actualMessage.syncState)
        assertEquals(DirectMessageKind.MESSAGE, actualMessage.kind)
        assertEquals(42_000L, actualMessage.createdAtMillis)
    }

    @Test
    fun splitStoresTotalPayerAndHalfShareRoundedDown() = runBlocking {
        val inputSplit: DirectChatRuleInput = DirectChatRuleInput("friend-1", "Dinner", 20_401L, "INR", isPaidBySelf = false)
        service.executeRule("add_direct_split", inputSplit)
        val actualSplit: DirectMessageEntity = repository.messages.values.single()
        assertEquals(DirectMessageKind.SPLIT_REQUEST, actualSplit.kind)
        assertFalse(actualSplit.isSplit)
        assertEquals(20_401L, actualSplit.amountMinor)
        assertEquals(10_200L, actualSplit.nonPayerShareMinor)
        assertFalse(actualSplit.isPaidBySelf)
    }

    @Test
    fun rulesDenyUnknownFriendsMissingIdentityAndInvalidInput() = runBlocking {
        assertDenied("friend_exists", DirectChatRuleInput(friendId = "missing", text = "hi"))
        assertDenied("friend_has_public_id", DirectChatRuleInput(friendId = "friend-2", text = "hi"))
        assertDenied("direct_message_valid", DirectChatRuleInput(friendId = "friend-1", text = "   "))
        assertDenied("direct_message_valid", DirectChatRuleInput(friendId = "friend-1", text = "x".repeat(DirectChatWire.MAX_MESSAGE_LENGTH + 1)))
        assertTrue(repository.messages.isEmpty())
    }

    @Test
    fun splitRuleDeniesEmptyTitleNonPositiveAmountAndBadCurrency() = runBlocking {
        val deniedInputs: List<DirectChatRuleInput> = listOf(
            DirectChatRuleInput("friend-1", " ", 100L, "INR"),
            DirectChatRuleInput("friend-1", "Lunch", 0L, "INR"),
            DirectChatRuleInput("friend-1", "Lunch", DirectChatWire.MAX_AMOUNT_MINOR + 1, "INR"),
            DirectChatRuleInput("friend-1", "Lunch", 100L, "rupees"),
        )
        deniedInputs.forEach { input: DirectChatRuleInput -> assertDenied("direct_split_valid", input, "add_direct_split") }
        assertTrue(repository.messages.isEmpty())
    }

    @Test
    fun failedActionRollsBackEveryWrite() = runBlocking {
        repository.failSave = true
        val actualResult: ExecutionResult = service.executeRule("send_direct_message", DirectChatRuleInput(friendId = "friend-1", text = "hi"))
        assertTrue(actualResult.toString(), actualResult is ExecutionResult.ActionFailed)
        assertTrue(repository.messages.isEmpty())
    }

    @Test
    fun inboxStoresFriendMessageAndIgnoresDuplicates() = runBlocking {
        val inputRumor: InboundDirectRumor = rumor("rumor-1", peerId, "hey", emptyArray())
        assertTrue(inbox.receive(inputRumor))
        assertFalse(inbox.receive(inputRumor))
        val actualMessage: DirectMessageEntity = repository.messages.getValue("rumor-1")
        assertFalse(actualMessage.isOutgoing)
        assertEquals("friend-1", actualMessage.friendId)
        assertEquals(DirectSyncState.RECEIVED, actualMessage.syncState)
    }

    @Test
    fun inboxReportsEachNewMessageOnceForNotification() = runBlocking {
        val mockNotified: MutableList<DirectMessageEntity> = mutableListOf()
        val inputInbox: DirectChatInbox = DirectChatInbox(repository, onStored = { mockNotified.add(it) })
        val inputRumor: InboundDirectRumor = rumor("rumor-1", peerId, "hey", emptyArray())
        inputInbox.receive(inputRumor)
        inputInbox.receive(inputRumor)
        assertEquals(listOf("rumor-1"), mockNotified.map { it.id })
    }

    @Test
    fun inboxStoresIncomingMessageWithItsRumorIdAndNotifiesOnce() = runBlocking {
        val mockNotified: MutableList<DirectMessageEntity> = mutableListOf()
        val inputInbox: DirectChatInbox = DirectChatInbox(repository, onStored = { mockNotified.add(it) })
        val inputRumor: InboundDirectRumor = rumor(rumorIdOne, peerId, "hey", emptyArray())
        assertTrue(inputInbox.receive(inputRumor))
        val actualMessage: DirectMessageEntity = repository.messages.getValue(rumorIdOne)
        assertEquals(rumorIdOne, actualMessage.rumorId)
        assertEquals(DirectSyncState.RECEIVED, actualMessage.syncState)
        assertEquals(1, mockNotified.size)
    }

    @Test
    fun inboxIgnoresDuplicateIncomingRumorWithoutStoringOrNotifyingAgain() = runBlocking {
        val mockNotified: MutableList<DirectMessageEntity> = mutableListOf()
        val inputInbox: DirectChatInbox = DirectChatInbox(repository, onStored = { mockNotified.add(it) })
        val inputRumor: InboundDirectRumor = rumor(rumorIdOne, peerId, "hey", emptyArray())
        assertTrue(inputInbox.receive(inputRumor))
        assertFalse(inputInbox.receive(inputRumor))
        assertEquals(1, repository.messages.size)
        assertEquals(1, mockNotified.size)
    }

    @Test
    fun inboxStoresOwnCopyFromAnotherDeviceAsSentWithoutNotifying() = runBlocking {
        val mockNotified: MutableList<DirectMessageEntity> = mutableListOf()
        val inputInbox: DirectChatInbox = DirectChatInbox(repository, onStored = { mockNotified.add(it) }, ownPublicId = { ownId })
        val inputRumor: InboundDirectRumor = rumor(rumorIdOne, ownId, "sent from laptop", arrayOf(arrayOf("p", peerId)))
        assertTrue(inputInbox.receive(inputRumor))
        val actualMessage: DirectMessageEntity = repository.messages.getValue(rumorIdOne)
        assertTrue(actualMessage.isOutgoing)
        assertEquals(DirectSyncState.SENT, actualMessage.syncState)
        assertEquals("friend-1", actualMessage.friendId)
        assertEquals(rumorIdOne, actualMessage.rumorId)
        assertTrue(mockNotified.isEmpty())
    }

    @Test
    fun inboxIgnoresSecondOwnCopyWithTheSameRumorId() = runBlocking {
        val inputInbox: DirectChatInbox = DirectChatInbox(repository, ownPublicId = { ownId })
        val inputRumor: InboundDirectRumor = rumor(rumorIdOne, ownId, "sent from laptop", arrayOf(arrayOf("p", peerId)))
        assertTrue(inputInbox.receive(inputRumor))
        assertFalse(inputInbox.receive(inputRumor))
        assertEquals(1, repository.messages.size)
    }

    @Test
    fun inboxSkipsOwnCopyWhenLocalOutgoingRowAlreadyHasItsRumorId() = runBlocking {
        repository.messages["message-7"] = sentMessage("message-7", rumorIdOne)
        val inputInbox: DirectChatInbox = DirectChatInbox(repository, ownPublicId = { ownId })
        val inputRumor: InboundDirectRumor = rumor(rumorIdOne, ownId, "sent from laptop", arrayOf(arrayOf("p", peerId)))
        assertFalse(inputInbox.receive(inputRumor))
        assertEquals(listOf("message-7"), repository.messages.keys.toList())
    }

    @Test
    fun deliveredReceiptUpgradesSentMessageToDelivered() = runBlocking {
        repository.messages["message-1"] = sentMessage("message-1", rumorIdOne)
        val inputRumor: InboundDirectRumor = receiptRumor(peerId, DirectReceiptLevel.DELIVERED, listOf(rumorIdOne))
        assertFalse(inbox.receive(inputRumor))
        assertEquals(DirectSyncState.DELIVERED, repository.messages.getValue("message-1").syncState)
    }

    @Test
    fun readReceiptUpgradesSentMessageToReadAndDeliveredNeverDowngradesIt() = runBlocking {
        repository.messages["message-1"] = sentMessage("message-1", rumorIdOne)
        assertFalse(inbox.receive(receiptRumor(peerId, DirectReceiptLevel.READ, listOf(rumorIdOne))))
        assertEquals(DirectSyncState.READ, repository.messages.getValue("message-1").syncState)
        assertFalse(inbox.receive(receiptRumor(peerId, DirectReceiptLevel.DELIVERED, listOf(rumorIdOne))))
        assertEquals(DirectSyncState.READ, repository.messages.getValue("message-1").syncState)
    }

    @Test
    fun receiptFromUnknownSenderChangesNothing() = runBlocking {
        repository.messages["message-1"] = sentMessage("message-1", rumorIdOne)
        val inputFriendCount: Int = repository.friends.size
        assertFalse(inbox.receive(receiptRumor(strangerId, DirectReceiptLevel.READ, listOf(rumorIdOne))))
        assertEquals(DirectSyncState.SENT, repository.messages.getValue("message-1").syncState)
        assertEquals(inputFriendCount, repository.friends.size)
    }

    @Test
    fun malformedReceiptsAreIgnored() = runBlocking {
        repository.messages["message-1"] = sentMessage("message-1", rumorIdOne)
        val inputMalformedRumors: List<InboundDirectRumor> = listOf(
            InboundDirectRumor("receipt-1", peerId, 1_000L, "", arrayOf(arrayOf(DirectChatWire.TAG_NAME, DirectChatWire.RECEIPT_TYPE, DirectReceiptLevel.READ)), DirectChatWire.RECEIPT_KIND),
            InboundDirectRumor("receipt-2", peerId, 1_000L, "", arrayOf(arrayOf(DirectChatWire.TAG_NAME, DirectChatWire.RECEIPT_TYPE, "seen"), arrayOf("e", rumorIdOne)), DirectChatWire.RECEIPT_KIND),
            InboundDirectRumor("receipt-3", peerId, 1_000L, "", arrayOf(arrayOf("e", rumorIdOne)), DirectChatWire.RECEIPT_KIND),
            InboundDirectRumor("receipt-4", peerId, 1_000L, "", arrayOf(arrayOf(DirectChatWire.TAG_NAME, DirectChatWire.RECEIPT_TYPE, DirectReceiptLevel.READ), arrayOf("e", "NOT-HEX")), DirectChatWire.RECEIPT_KIND),
        )
        inputMalformedRumors.forEach { inputRumor: InboundDirectRumor -> assertFalse(inbox.receive(inputRumor)) }
        assertEquals(DirectSyncState.SENT, repository.messages.getValue("message-1").syncState)
    }

    @Test
    fun inboxStoresSplitWithPayerFromTheSendersPointOfView() = runBlocking {
        val inputSplit: DirectChatPayload.Split = DirectChatPayload.Split("Cab", 15_000L, "INR", isPaidBySender = true)
        val inputRumor: InboundDirectRumor = rumor("rumor-2", peerId, DirectChatWire.content(inputSplit), DirectChatWire.tags(inputSplit).toTypedArray())
        assertTrue(inbox.receive(inputRumor))
        val actualSplit: DirectMessageEntity = repository.messages.getValue("rumor-2")
        assertTrue(actualSplit.isSplit)
        assertFalse(actualSplit.isPaidBySelf)
        assertEquals(7_500L, actualSplit.nonPayerShareMinor)
        assertEquals("Cab", actualSplit.text)
    }

    @Test
    fun inboxDropsMalformedPayloadsWithoutCreatingContacts() = runBlocking {
        val inputFriendCount: Int = repository.friends.size
        assertFalse(inbox.receive(rumor("rumor-4", strangerId, "   ", emptyArray())))
        val malformedTag: Array<Array<String>> = arrayOf(arrayOf(DirectChatWire.TAG_NAME, DirectChatWire.SPLIT_TYPE, "Lunch", "-5", "INR", "1"))
        assertFalse(inbox.receive(rumor("rumor-5", peerId, "Lunch", malformedTag)))
        assertTrue(repository.messages.isEmpty())
        assertEquals(inputFriendCount, repository.friends.size)
    }

    @Test
    fun inboxCreatesOneContactForAnUnknownSenderAndReusesIt() = runBlocking {
        val inputFriendCount: Int = repository.friends.size
        val inputInbox: DirectChatInbox = DirectChatInbox(repository, newId = { "contact-1" })
        assertTrue(inputInbox.receive(rumor("rumor-3", strangerId, "hello", emptyArray())))
        assertTrue(inputInbox.receive(rumor("rumor-6", strangerId, "again", emptyArray())))
        val actualContact: Friend = repository.friends.getValue("contact-1")
        assertEquals("New contact ${strangerId.take(6)}", actualContact.name)
        assertEquals(strangerId, repository.publicIds["contact-1"])
        assertEquals(listOf("contact-1", "contact-1"), repository.messages.values.map { it.friendId })
        assertEquals(inputFriendCount + 1, repository.friends.size)
    }

    @Test
    fun retryRequeuesFailedMessageAndKeepsItsGiftWrap() = runBlocking {
        val inputMessage: DirectMessageEntity = failedMessage("message-9", wrapEventJson = "{\"id\":\"wrap\"}")
        repository.messages[inputMessage.id] = inputMessage
        val actualResult: ExecutionResult = service.executeRule("retry_direct_message", DirectChatRuleInput(friendId = "friend-1", messageId = inputMessage.id))
        assertTrue(actualResult.toString(), actualResult is ExecutionResult.Success)
        val actualMessage: DirectMessageEntity = repository.messages.getValue(inputMessage.id)
        assertEquals(DirectSyncState.PENDING, actualMessage.syncState)
        assertEquals("{\"id\":\"wrap\"}", actualMessage.wrapEventJson)
    }

    @Test
    fun retryIsDeniedForMessagesThatHaveNotFailed() = runBlocking {
        service.executeRule("send_direct_message", DirectChatRuleInput(friendId = "friend-1", text = "hi"))
        val inputMessageId: String = repository.messages.keys.single()
        assertDenied("direct_message_failed", DirectChatRuleInput(friendId = "friend-1", messageId = inputMessageId), "retry_direct_message")
        assertEquals(DirectSyncState.PENDING, repository.messages.getValue(inputMessageId).syncState)
    }

    @Test
    fun retryIsDeniedForAnotherFriendsMessageOrAMissingPublicId() = runBlocking {
        repository.messages["message-9"] = failedMessage("message-9")
        repository.friends["friend-3"] = Friend("friend-3", "Ravi", 0L)
        repository.publicIds["friend-3"] = strangerId
        assertDenied("direct_message_failed", DirectChatRuleInput(friendId = "friend-3", messageId = "message-9"), "retry_direct_message")
        repository.publicIds.remove("friend-1")
        assertDenied("friend_has_public_id", DirectChatRuleInput(friendId = "friend-1", messageId = "message-9"), "retry_direct_message")
        assertEquals(DirectSyncState.FAILED, repository.messages.getValue("message-9").syncState)
    }

    @Test
    fun markSeenMarksOnlyThatFriendsUnseenIncomingMessages() = runBlocking {
        repository.messages["incoming-1"] = incomingMessage("incoming-1", "friend-1", isSeen = false)
        repository.messages["incoming-2"] = incomingMessage("incoming-2", "friend-2", isSeen = false)
        repository.messages["incoming-3"] = incomingMessage("incoming-3", "friend-1", isSeen = true)
        repository.messages["outgoing-1"] = sentMessage("outgoing-1", rumorId = null)
        val actualResult: ExecutionResult = service.executeRule("mark_direct_chat_seen", DirectChatRuleInput(friendId = "friend-1"))
        assertTrue(actualResult.toString(), actualResult is ExecutionResult.Success)
        assertTrue(repository.messages.getValue("incoming-1").isSeen)
        assertFalse(repository.messages.getValue("incoming-2").isSeen)
        assertTrue(repository.messages.getValue("incoming-3").isSeen)
        assertFalse(repository.messages.getValue("outgoing-1").isSeen)
    }

    @Test
    fun deletingTheFriendCascadesToTheirChat() = runBlocking {
        service.executeRule("send_direct_message", DirectChatRuleInput(friendId = "friend-1", text = "hi"))
        repository.deleteFriend("friend-1")
        assertNull(repository.messages.values.firstOrNull())
    }

    @Test
    fun editingUnsentMessageChangesItsTextInPlaceWithoutAddingRow() = runBlocking {
        repository.messages["message-1"] = ownEntry("message-1", rumorId = null, text = "hi")
        val actualResult: ExecutionResult = service.executeRule("edit_direct_message", DirectChatRuleInput(friendId = "friend-1", text = "  hello  ", messageId = "message-1"))
        assertTrue(actualResult.toString(), actualResult is ExecutionResult.Success)
        assertEquals(listOf("message-1"), repository.messages.keys.toList())
        assertEquals("hello", repository.messages.getValue("message-1").text)
    }

    @Test
    fun editingSentMessageAddsPendingEditRowPointingAtTheOriginalRumor() = runBlocking {
        repository.messages["message-1"] = ownEntry("message-1", rumorId = rumorIdOne, text = "hi")
        val actualResult: ExecutionResult = service.executeRule("edit_direct_message", DirectChatRuleInput(friendId = "friend-1", text = "  hello  ", messageId = "message-1"))
        assertTrue(actualResult.toString(), actualResult is ExecutionResult.Success)
        val actualEdit: DirectMessageEntity = repository.messages.values.single { it.isChange }
        assertEquals(DirectMessageAction.EDIT, actualEdit.action)
        assertEquals(rumorIdOne, actualEdit.referenceRumorId)
        assertEquals("hello", actualEdit.text)
        assertEquals(DirectSyncState.PENDING, actualEdit.syncState)
        assertEquals(42_000L, actualEdit.createdAtMillis)
        assertEquals("hi", repository.messages.getValue("message-1").text)
    }

    @Test
    fun editIsDeniedForIncomingSplitDeletedOldAndUnchangedMessages() = runBlocking {
        repository.messages["incoming-1"] = incomingMessage("incoming-1", "friend-1", isSeen = true)
        repository.messages["split-1"] = ownEntry("split-1", rumorId = rumorIdOne, kind = DirectMessageKind.SPLIT)
        repository.messages["deleted-1"] = ownEntry("deleted-1", rumorId = rumorIdTwo)
        repository.messages["delete-1"] = changeEntry("delete-1", rumorIdTwo, DirectMessageAction.DELETE)
        repository.messages["old-1"] = ownEntry("old-1", rumorId = "3".repeat(64), createdAtMillis = 42_000L - DirectChatProjection.EDIT_WINDOW_MILLIS - 1L)
        repository.messages["same-1"] = ownEntry("same-1", rumorId = "4".repeat(64), text = "hi")
        val inputCount: Int = repository.messages.size
        assertDenied("direct_message_editable", DirectChatRuleInput(friendId = "friend-1", text = "changed", messageId = "incoming-1"), "edit_direct_message")
        assertDenied("direct_message_editable", DirectChatRuleInput(friendId = "friend-1", text = "changed", messageId = "split-1"), "edit_direct_message")
        assertDenied("direct_message_editable", DirectChatRuleInput(friendId = "friend-1", text = "changed", messageId = "deleted-1"), "edit_direct_message")
        assertDenied("direct_message_editable", DirectChatRuleInput(friendId = "friend-1", text = "changed", messageId = "old-1"), "edit_direct_message")
        assertDenied("direct_message_editable", DirectChatRuleInput(friendId = "friend-1", text = "  hi  ", messageId = "same-1"), "edit_direct_message")
        assertEquals(inputCount, repository.messages.size)
    }

    @Test
    fun deletingSentMessageAddsDeleteRowAndKeepsTheOriginal() = runBlocking {
        repository.messages["message-1"] = ownEntry("message-1", rumorId = rumorIdOne)
        val actualResult: ExecutionResult = service.executeRule("delete_direct_message", DirectChatRuleInput(friendId = "friend-1", messageId = "message-1"))
        assertTrue(actualResult.toString(), actualResult is ExecutionResult.Success)
        val actualDelete: DirectMessageEntity = repository.messages.values.single { it.isChange }
        assertEquals(DirectMessageAction.DELETE, actualDelete.action)
        assertEquals(rumorIdOne, actualDelete.referenceRumorId)
        assertTrue(repository.messages.containsKey("message-1"))
    }

    @Test
    fun deletingUnsentMessageRemovesItWithoutAddingRow() = runBlocking {
        repository.messages["message-1"] = ownEntry("message-1", rumorId = null)
        val actualResult: ExecutionResult = service.executeRule("delete_direct_message", DirectChatRuleInput(friendId = "friend-1", messageId = "message-1"))
        assertTrue(actualResult.toString(), actualResult is ExecutionResult.Success)
        assertTrue(repository.messages.isEmpty())
    }

    @Test
    fun requestingASettlementStoresAnOutgoingClaimThatMovesNoBalanceYet() = runBlocking {
        val actualResult: ExecutionResult = service.executeRule("request_direct_settlement", DirectChatRuleInput("friend-1", "UPI settlement", 5_000L, "INR"))
        assertTrue(actualResult.toString(), actualResult is ExecutionResult.Success)
        val actualClaim: DirectMessageEntity = repository.messages.values.single()
        assertEquals(DirectMessageKind.SETTLEMENT, actualClaim.kind)
        assertTrue(actualClaim.isOutgoing)
        assertFalse(actualClaim.isSplit)
    }

    @Test
    fun settlementAmountIsCappedSoItsDoubledSplitStillFits() = runBlocking {
        assertDenied("direct_settlement_valid", DirectChatRuleInput("friend-1", "UPI settlement", DirectChatWire.MAX_AMOUNT_MINOR, "INR"), "request_direct_settlement")
    }

    @Test
    fun theFriendCanApproveAnIncomingSettlementOnce() = runBlocking {
        repository.messages["claim"] = incomingMessage("claim", "friend-1", isSeen = true).copy(kind = DirectMessageKind.SETTLEMENT, text = "UPI settlement", amountMinor = 5_000L, currencyCode = "INR", rumorId = rumorIdOne)
        val inputApprove: DirectChatRuleInput = DirectChatRuleInput(friendId = "friend-1", messageId = "claim", isApproved = true)
        assertTrue(service.executeRule("answer_direct_settlement", inputApprove) is ExecutionResult.Success)
        val actualAnswer: DirectMessageEntity = repository.messages.values.single { it.isChange }
        assertEquals(DirectMessageAction.APPROVE, actualAnswer.action)
        assertEquals(rumorIdOne, actualAnswer.referenceRumorId)
        assertDenied("direct_settlement_answerable", inputApprove, "answer_direct_settlement")
    }

    @Test
    fun theFriendCanAnswerASplitTheyWereAskedToApprove() = runBlocking {
        repository.messages["ask"] = incomingMessage("ask", "friend-1", isSeen = true).copy(kind = DirectMessageKind.SPLIT_REQUEST, text = "Dinner", amountMinor = 5_000L, currencyCode = "INR", rumorId = rumorIdOne)
        val inputDecline: DirectChatRuleInput = DirectChatRuleInput(friendId = "friend-1", messageId = "ask", isApproved = false)
        assertTrue(service.executeRule("answer_direct_settlement", inputDecline) is ExecutionResult.Success)
        assertEquals(DirectMessageAction.DECLINE, repository.messages.values.single { it.isChange }.action)
    }

    @Test
    fun youCannotAnswerASplitYouSent() = runBlocking {
        repository.messages["ask"] = ownEntry("ask", rumorId = rumorIdOne, kind = DirectMessageKind.SPLIT_REQUEST)
        assertDenied("direct_settlement_answerable", DirectChatRuleInput(friendId = "friend-1", messageId = "ask", isApproved = true), "answer_direct_settlement")
    }

    @Test
    fun youCannotAnswerYourOwnSettlement() = runBlocking {
        repository.messages["claim"] = ownEntry("claim", rumorId = rumorIdOne, kind = DirectMessageKind.SETTLEMENT)
        assertDenied("direct_settlement_answerable", DirectChatRuleInput(friendId = "friend-1", messageId = "claim", isApproved = true), "answer_direct_settlement")
    }

    @Test
    fun deletingIncomingMessageIsDenied() = runBlocking {
        repository.messages["incoming-1"] = incomingMessage("incoming-1", "friend-1", isSeen = true)
        assertDenied("direct_message_deletable", DirectChatRuleInput(friendId = "friend-1", messageId = "incoming-1"), "delete_direct_message")
        assertEquals(listOf("incoming-1"), repository.messages.keys.toList())
    }

    @Test
    fun inboxStoresIncomingEditAsChangeRowWithoutNotifying() = runBlocking {
        val mockNotified: MutableList<DirectMessageEntity> = mutableListOf()
        val inputInbox: DirectChatInbox = DirectChatInbox(repository, onStored = { mockNotified.add(it) })
        val inputRumor: InboundDirectRumor = changeRumor("edit-rumor", peerId, DirectChatPayload.Edit(rumorIdOne, "edited text"))
        assertTrue(inputInbox.receive(inputRumor))
        val actualChange: DirectMessageEntity = repository.messages.getValue("edit-rumor")
        assertEquals(DirectMessageAction.EDIT, actualChange.action)
        assertEquals(rumorIdOne, actualChange.referenceRumorId)
        assertEquals("edited text", actualChange.text)
        assertFalse(actualChange.isOutgoing)
        assertEquals("friend-1", actualChange.friendId)
        assertTrue(mockNotified.isEmpty())
    }

    @Test
    fun inboxStoresOwnDeleteFromAnotherDeviceAsOutgoingChangeRow() = runBlocking {
        val inputInbox: DirectChatInbox = DirectChatInbox(repository, ownPublicId = { ownId })
        val inputRumor: InboundDirectRumor = changeRumor("delete-rumor", ownId, DirectChatPayload.Delete(rumorIdOne))
        assertTrue(inputInbox.receive(inputRumor))
        val actualChange: DirectMessageEntity = repository.messages.getValue("delete-rumor")
        assertEquals(DirectMessageAction.DELETE, actualChange.action)
        assertEquals(rumorIdOne, actualChange.referenceRumorId)
        assertTrue(actualChange.isOutgoing)
        assertEquals("friend-1", actualChange.friendId)
        assertEquals(DirectSyncState.SENT, actualChange.syncState)
    }

    private fun ownEntry(id: String, rumorId: String?, text: String = "hi", kind: String = DirectMessageKind.MESSAGE, createdAtMillis: Long = 1_000L): DirectMessageEntity =
        DirectMessageEntity(
            id = id, friendId = "friend-1", isOutgoing = true, kind = kind, text = text, amountMinor = 0L,
            currencyCode = "", isPaidBySender = true, createdAtMillis = createdAtMillis, syncState = DirectSyncState.SENT, rumorId = rumorId,
        )

    private fun changeEntry(id: String, referenceRumorId: String, action: String): DirectMessageEntity = DirectMessageEntity(
        id = id, friendId = "friend-1", isOutgoing = true, kind = DirectMessageKind.MESSAGE, text = "", amountMinor = 0L,
        currencyCode = "", isPaidBySender = true, createdAtMillis = 2_000L, syncState = DirectSyncState.PENDING,
        action = action, referenceRumorId = referenceRumorId,
    )

    private fun changeRumor(id: String, sender: String, payload: DirectChatPayload): InboundDirectRumor = InboundDirectRumor(
        id = id, senderPublicId = sender, createdAtMillis = 2_000L, content = DirectChatWire.content(payload),
        tags = (DirectChatWire.tags(payload) + listOf(arrayOf("p", peerId))).toTypedArray(), kind = DirectChatWire.CHANGE_KIND,
    )

    private suspend fun assertDenied(condition: String, input: DirectChatRuleInput, ruleId: String = "send_direct_message"): Unit {
        val actualResult: ExecutionResult = service.executeRule(ruleId, input)
        assertTrue(actualResult.toString(), actualResult is ExecutionResult.ValidationFailed)
        assertEquals(condition, (actualResult as ExecutionResult.ValidationFailed).violation.condition)
    }

    private fun failedMessage(id: String, wrapEventJson: String? = null): DirectMessageEntity = DirectMessageEntity(
        id = id, friendId = "friend-1", isOutgoing = true, kind = DirectMessageKind.MESSAGE, text = "hi", amountMinor = 0L,
        currencyCode = "", isPaidBySender = true, createdAtMillis = 1_000L, syncState = DirectSyncState.FAILED, wrapEventJson = wrapEventJson,
    )

    private fun sentMessage(id: String, rumorId: String?): DirectMessageEntity = DirectMessageEntity(
        id = id, friendId = "friend-1", isOutgoing = true, kind = DirectMessageKind.MESSAGE, text = "hi", amountMinor = 0L,
        currencyCode = "", isPaidBySender = true, createdAtMillis = 1_000L, syncState = DirectSyncState.SENT, rumorId = rumorId,
    )

    private fun incomingMessage(id: String, friendId: String, isSeen: Boolean): DirectMessageEntity = DirectMessageEntity(
        id = id, friendId = friendId, isOutgoing = false, kind = DirectMessageKind.MESSAGE, text = "hey", amountMinor = 0L,
        currencyCode = "", isPaidBySender = false, createdAtMillis = 1_000L, syncState = DirectSyncState.RECEIVED, rumorId = id, isSeen = isSeen,
    )

    private fun receiptRumor(senderPublicId: String, level: String, rumorIds: List<String>): InboundDirectRumor = InboundDirectRumor(
        id = "receipt-rumor", senderPublicId = senderPublicId, createdAtMillis = 1_000L, content = "",
        tags = DirectChatWire.tags(DirectChatPayload.Receipt(level, rumorIds)).toTypedArray(), kind = DirectChatWire.RECEIPT_KIND,
    )

    private fun rumor(id: String, sender: String, content: String, tags: Array<Array<String>>): InboundDirectRumor =
        InboundDirectRumor(id, sender, 1_000L, content, tags)

    private fun readYaml(): String = listOf(File("rules/direct_chat.yaml"), File("app/rules/direct_chat.yaml")).first { it.exists() }.readText()

    private class FakeDirectChatRepository : DirectChatRepository {
        val friends: MutableMap<String, Friend> = mutableMapOf()
        val publicIds: MutableMap<String, String> = mutableMapOf()
        val messages: MutableMap<String, DirectMessageEntity> = linkedMapOf()
        var failSave: Boolean = false

        override suspend fun <T> withTransaction(block: suspend () -> T): T {
            val previousMessages: Map<String, DirectMessageEntity> = messages.toMap()
            try {
                return block()
            } catch (failure: Throwable) {
                messages.clear()
                messages.putAll(previousMessages)
                throw failure
            }
        }

        override suspend fun findFriend(friendId: String): Friend? = friends[friendId]
        override suspend fun findPublicId(friendId: String): String? = publicIds[friendId]
        override suspend fun findFriendId(publicId: String): String? = publicIds.entries.firstOrNull { it.value == publicId }?.key
        override suspend fun findMessage(id: String): DirectMessageEntity? = messages[id]
        override suspend fun findByRumorId(rumorId: String): DirectMessageEntity? = messages.values.firstOrNull { it.rumorId == rumorId }
        override suspend fun findChanges(referenceRumorId: String): List<DirectMessageEntity> = messages.values
            .filter { it.isChange && it.referenceRumorId == referenceRumorId }
            .sortedWith(compareBy({ it.createdAtMillis }, { it.id }))
        override suspend fun updateUnsentText(id: String, text: String): Boolean {
            val target: DirectMessageEntity = messages[id]?.takeIf { it.rumorId == null } ?: return false
            messages[id] = target.copy(text = text)
            return true
        }
        override suspend fun deleteUnsent(id: String): Boolean {
            val target: DirectMessageEntity = messages[id]?.takeIf { it.rumorId == null } ?: return false
            messages.remove(target.id)
            return true
        }
        override suspend fun saveWraps(id: String, wrapEventJson: String, selfWrapEventJson: String?, rumorId: String): Unit {
            messages[id]?.let { messages[id] = it.copy(wrapEventJson = wrapEventJson, selfWrapEventJson = selfWrapEventJson, rumorId = rumorId) }
        }
        override suspend fun receiptsDue(): List<DirectMessageEntity> = messages.values
            .filter { !it.isOutgoing && (it.receiptSent == DirectReceiptLevel.NONE || (it.isSeen && it.receiptSent != DirectReceiptLevel.READ)) }
            .sortedWith(compareBy({ it.createdAtMillis }, { it.id }))
        override suspend fun markReceiptSent(ids: List<String>, level: String): Unit {
            ids.forEach { id: String -> messages[id]?.let { messages[id] = it.copy(receiptSent = level) } }
        }
        override suspend fun markSeen(friendId: String): Int =
            updateMessages({ it.friendId == friendId && !it.isOutgoing && !it.isSeen }) { it.copy(isSeen = true) }
        override suspend fun applyReceipt(friendId: String, level: String, rumorIds: List<String>): Unit {
            if (level == DirectReceiptLevel.READ) {
                updateMessages({ it.friendId == friendId && it.isOutgoing && it.rumorId in rumorIds }) { it.copy(syncState = DirectSyncState.READ) }
            } else {
                val upgradableStates: List<String> = listOf(DirectSyncState.PENDING, DirectSyncState.SENT, DirectSyncState.FAILED)
                updateMessages({ it.friendId == friendId && it.isOutgoing && it.rumorId in rumorIds && it.syncState in upgradableStates }) { it.copy(syncState = DirectSyncState.DELIVERED) }
            }
        }
        override suspend fun saveMessage(message: DirectMessageEntity): Boolean {
            if (failSave) {
                messages[message.id] = message
                error("disk full")
            }
            return messages.putIfAbsent(message.id, message) == null
        }
        override suspend fun saveContact(friend: Friend, publicId: String): Unit {
            friends[friend.id] = friend
            publicIds[friend.id] = publicId
        }
        override suspend fun pendingMessages(): List<DirectMessageEntity> = messages.values.filter { it.isOutgoing && it.syncState == DirectSyncState.PENDING }
        override suspend fun markDelivery(id: String, syncState: String, wrapEventJson: String?): Unit {
            messages[id]?.let { messages[id] = it.copy(syncState = syncState, wrapEventJson = wrapEventJson) }
        }
        fun deleteFriend(friendId: String): Unit {
            friends.remove(friendId)
            messages.values.removeAll { it.friendId == friendId }
        }

        private fun updateMessages(predicate: (DirectMessageEntity) -> Boolean, transform: (DirectMessageEntity) -> DirectMessageEntity): Int {
            val matchingIds: List<String> = messages.values.filter(predicate).map { it.id }
            matchingIds.forEach { id: String -> messages[id] = transform(messages.getValue(id)) }
            return matchingIds.size
        }
    }
}
