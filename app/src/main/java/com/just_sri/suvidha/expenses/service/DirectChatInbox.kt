package com.just_sri.suvidha.expenses.service

import com.just_sri.suvidha.expenses.data.DirectChatRepository
import com.just_sri.suvidha.expenses.data.DirectMessageAction
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import com.just_sri.suvidha.expenses.data.DirectSyncState
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.domain.DirectChatPayload
import com.just_sri.suvidha.expenses.domain.DirectChatWire
import java.util.UUID

/** An authenticated NIP-17 rumor, after the seal and gift wrap have been verified and removed. */
internal data class InboundDirectRumor(
    val id: String,
    val senderPublicId: String,
    val createdAtMillis: Long,
    val content: String,
    val tags: Array<Array<String>>,
    val kind: Int = CHAT_MESSAGE_KIND,
) {
    val recipientPublicId: String? get() = tags.firstOrNull { it.size >= 2 && it[0] == "p" }?.get(1)
}

/**
 * Stores direct chat entries and applies receipts. A first message from an unknown sender creates a contact the user can rename;
 * a copy of your own message sent from another of your devices is stored as outgoing. Malformed payloads are dropped.
 */
internal class DirectChatInbox(
    private val repository: DirectChatRepository,
    private val onStored: suspend (DirectMessageEntity) -> Unit = {},
    private val ownPublicId: suspend () -> String? = { null },
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    /** Returns true when the rumor changed local state: a new entry was stored. Receipts return false. */
    suspend fun receive(rumor: InboundDirectRumor): Boolean {
        if (rumor.kind == DirectChatWire.RECEIPT_KIND) return applyReceipt(rumor)
        val payload: DirectChatPayload = decodeEntry(rumor) ?: return false
        return if (rumor.senderPublicId == ownPublicId()) storeOwnCopy(rumor, payload) else storeIncoming(rumor, payload)
    }

    /** Chat rumors carry messages and splits; change rumors carry edits and deletes. Anything else is dropped. */
    private fun decodeEntry(rumor: InboundDirectRumor): DirectChatPayload? = when (rumor.kind) {
        DirectChatWire.CHANGE_KIND -> DirectChatWire.decodeChange(rumor.content, rumor.tags)
        else -> DirectChatWire.decode(rumor.content, rumor.tags)?.takeUnless { it is DirectChatPayload.Receipt }
    }

    private suspend fun applyReceipt(rumor: InboundDirectRumor): Boolean {
        val receipt: DirectChatPayload.Receipt = DirectChatWire.decodeReceipt(rumor.tags) ?: return false
        val friendId: String = repository.findFriendId(rumor.senderPublicId) ?: return false
        repository.applyReceipt(friendId, receipt.level, receipt.rumorIds)
        return false
    }

    private suspend fun storeIncoming(rumor: InboundDirectRumor, payload: DirectChatPayload): Boolean {
        val friendId: String = repository.findFriendId(rumor.senderPublicId) ?: createContact(rumor.senderPublicId, rumor.createdAtMillis)
        val message: DirectMessageEntity = entry(rumor, friendId, payload, isOutgoing = false, DirectSyncState.RECEIVED)
        val isNew: Boolean = repository.saveMessage(message)
        if (isNew && !message.isChange) onStored(message)
        return isNew
    }

    /** Your own message, sent from another device: stored once as outgoing and never notified. */
    private suspend fun storeOwnCopy(rumor: InboundDirectRumor, payload: DirectChatPayload): Boolean {
        val peerPublicId: String = rumor.recipientPublicId ?: return false
        if (repository.findByRumorId(rumor.id) != null) return false
        val friendId: String = repository.findFriendId(peerPublicId) ?: createContact(peerPublicId, rumor.createdAtMillis)
        return repository.saveMessage(entry(rumor, friendId, payload, isOutgoing = true, DirectSyncState.SENT))
    }

    private suspend fun createContact(publicId: String, createdAtMillis: Long): String {
        val contact: Friend = Friend(newId(), "$CONTACT_NAME_PREFIX${publicId.take(CONTACT_ID_LENGTH)}", createdAtMillis)
        repository.saveContact(contact, publicId)
        return contact.id
    }

    private fun entry(rumor: InboundDirectRumor, friendId: String, payload: DirectChatPayload, isOutgoing: Boolean, syncState: String): DirectMessageEntity {
        val base: DirectMessageEntity = DirectMessageEntity(
            id = rumor.id, friendId = friendId, isOutgoing = isOutgoing, kind = DirectMessageKind.MESSAGE, text = "", amountMinor = 0L,
            currencyCode = "", isPaidBySender = true, createdAtMillis = rumor.createdAtMillis, syncState = syncState, rumorId = rumor.id,
        )
        return when (payload) {
            is DirectChatPayload.Split -> base.copy(
                kind = if (payload.needsApproval) DirectMessageKind.SPLIT_REQUEST else DirectMessageKind.SPLIT, text = payload.title, amountMinor = payload.amountMinor,
                currencyCode = payload.currencyCode, isPaidBySender = payload.isPaidBySender, shareMinor = payload.shareMinor,
            )
            is DirectChatPayload.Settlement -> base.copy(
                kind = DirectMessageKind.SETTLEMENT, text = payload.title, amountMinor = payload.amountMinor, currencyCode = payload.currencyCode,
            )
            is DirectChatPayload.Answer -> base.copy(
                action = if (payload.isApproved) DirectMessageAction.APPROVE else DirectMessageAction.DECLINE, referenceRumorId = payload.referenceRumorId,
            )
            is DirectChatPayload.Message -> base.copy(text = payload.text)
            is DirectChatPayload.Edit -> base.copy(text = payload.text, action = DirectMessageAction.EDIT, referenceRumorId = payload.referenceRumorId)
            is DirectChatPayload.Delete -> base.copy(action = DirectMessageAction.DELETE, referenceRumorId = payload.referenceRumorId)
            is DirectChatPayload.Receipt -> base
        }
    }
}

private const val CHAT_MESSAGE_KIND: Int = 14
/** Placeholder name for a contact made from a first message; the UI asks the user to replace it. */
internal const val CONTACT_NAME_PREFIX: String = "New contact "
private const val CONTACT_ID_LENGTH: Int = 6
