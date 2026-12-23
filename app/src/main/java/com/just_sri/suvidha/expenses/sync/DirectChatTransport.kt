package com.just_sri.suvidha.expenses.sync

import com.just_sri.suvidha.expenses.data.DirectChatRepository
import com.just_sri.suvidha.expenses.data.DirectMessageAction
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectSyncState
import com.just_sri.suvidha.expenses.domain.DirectChatPayload
import com.just_sri.suvidha.expenses.domain.DirectChatWire
import com.just_sri.suvidha.expenses.domain.DirectDelivery
import com.just_sri.suvidha.expenses.domain.DirectReceipts
import com.just_sri.suvidha.expenses.identity.NostrIdentity
import com.vitorpamplona.quartz.nip01Core.core.Event
import com.vitorpamplona.quartz.nip01Core.crypto.EventHasher
import com.vitorpamplona.quartz.nip01Core.tags.people.PTag
import com.vitorpamplona.quartz.nip17Dm.NIP17Factory
import com.vitorpamplona.quartz.nip17Dm.messages.ChatMessageEvent
import com.vitorpamplona.quartz.nip59Giftwrap.wraps.GiftWrapEvent
import kotlinx.coroutines.CancellationException

private data class OutgoingWraps(val peerWrap: Event, val selfWrap: Event?, val rumorId: String)

/**
 * Delivers queued 1-to-1 chat entries as NIP-17 gift-wrapped direct messages, copies each to your own key for your other devices,
 * and sends delivered/read receipts for entries you received. The group (MLS) path is untouched.
 */
internal class DirectChatTransport(
    private val repository: DirectChatRepository,
    private val relay: PeerSplitRelaySync,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    suspend fun publishPending(identity: NostrIdentity): Unit {
        repository.pendingMessages().forEach { message: DirectMessageEntity -> publishQuietly(identity, message) }
        DirectReceipts.batches(repository.receiptsDue()).forEach { batch: DirectReceipts.Batch -> sendReceiptQuietly(identity, batch) }
    }

    private suspend fun publishQuietly(identity: NostrIdentity, message: DirectMessageEntity): Unit = try {
        publishOne(identity, message)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        recordFailedAttempt(repository.findMessage(message.id) ?: message)
    }

    private suspend fun publishOne(identity: NostrIdentity, message: DirectMessageEntity): Unit {
        val peerPublicId: String? = repository.findPublicId(message.friendId)
        if (peerPublicId == null) {
            repository.markDelivery(message.id, DirectSyncState.FAILED, message.wrapEventJson)
            return
        }
        val wraps: OutgoingWraps = storedWraps(message) ?: buildFor(identity, peerPublicId, message).also { built: OutgoingWraps ->
            repository.saveWraps(message.id, built.peerWrap.toJson(), built.selfWrap?.toJson(), built.rumorId)
        }
        wraps.selfWrap?.let { relay.publish(it, relay.relayUrls().toSet()) }
        if (relay.publish(wraps.peerWrap, relay.relayUrls().toSet())) repository.markDelivery(message.id, DirectSyncState.SENT, wraps.peerWrap.toJson())
        else recordFailedAttempt(message.copy(wrapEventJson = wraps.peerWrap.toJson()))
    }

    /** Wraps from an earlier attempt are reused so the friend can never receive the same entry twice. */
    private fun storedWraps(message: DirectMessageEntity): OutgoingWraps? {
        val peerWrap: Event = message.wrapEventJson?.let(Event::fromJson) ?: return null
        return OutgoingWraps(peerWrap, message.selfWrapEventJson?.let(Event::fromJson), message.rumorId.orEmpty())
    }

    /** Keeps retrying on later syncs inside the retry window, then shows the entry as failed until the user retries. */
    private suspend fun recordFailedAttempt(message: DirectMessageEntity): Unit {
        val nextState: String = DirectDelivery.stateAfterFailedAttempt(message, nowMillis())
        if (nextState != message.syncState) repository.markDelivery(message.id, nextState, message.wrapEventJson)
    }

    private suspend fun buildFor(identity: NostrIdentity, peerPublicId: String, message: DirectMessageEntity): OutgoingWraps =
        if (message.isChange) buildChangeWraps(identity, peerPublicId, message) else buildWraps(identity, peerPublicId, message)

    /** Edits and deletes use their own rumor kind; like messages, they are also wrapped to your own key for your other devices. */
    private suspend fun buildChangeWraps(identity: NostrIdentity, peerPublicId: String, message: DirectMessageEntity): OutgoingWraps {
        val referenceRumorId: String = message.referenceRumorId ?: error("An edit or delete must point at a sent message.")
        val payload: DirectChatPayload = when (message.action) {
            DirectMessageAction.DELETE -> DirectChatPayload.Delete(referenceRumorId)
            DirectMessageAction.APPROVE, DirectMessageAction.DECLINE -> DirectChatPayload.Answer(referenceRumorId, message.action == DirectMessageAction.APPROVE)
            else -> DirectChatPayload.Edit(referenceRumorId, message.text)
        }
        val tags: Array<Array<String>> = (DirectChatWire.tags(payload) + listOf(arrayOf("p", peerPublicId))).toTypedArray()
        val rumor: Event = rumorOf(identity, DirectChatWire.CHANGE_KIND, tags, DirectChatWire.content(payload), message.createdAtMillis / MILLIS_PER_SECOND)
        val wraps: List<GiftWrapEvent> = sealAndWrap(identity, rumor, setOf(peerPublicId, identity.publicKeyHex))
        return OutgoingWraps(wraps.first { it.recipientPubKey() == peerPublicId }, wraps.firstOrNull { it.recipientPubKey() == identity.publicKeyHex }, rumor.id)
    }

    private suspend fun buildWraps(identity: NostrIdentity, peerPublicId: String, message: DirectMessageEntity): OutgoingWraps {
        val payload: DirectChatPayload = payloadOf(message)
        val template = ChatMessageEvent.build(DirectChatWire.content(payload), listOf(PTag(peerPublicId)), message.createdAtMillis / MILLIS_PER_SECOND) {
            DirectChatWire.tags(payload).forEach { tag: Array<String> -> add(tag) }
        }
        val result: NIP17Factory.Result = NIP17Factory().createMessageNIP17(template, identity.signer)
        val peerWrap: Event = result.wraps.first { it.recipientPubKey() == peerPublicId }
        val selfWrap: Event? = result.wraps.firstOrNull { it.recipientPubKey() == identity.publicKeyHex }
        return OutgoingWraps(peerWrap, selfWrap, result.msg.id)
    }

    private suspend fun sendReceiptQuietly(identity: NostrIdentity, batch: DirectReceipts.Batch): Unit = try {
        val peerPublicId: String? = repository.findPublicId(batch.friendId)
        if (peerPublicId != null && relay.publish(buildReceiptWrap(identity, peerPublicId, batch), relay.relayUrls().toSet())) {
            repository.markReceiptSent(batch.messageIds, batch.level)
        } else Unit
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        // Receipts are best effort; the next sync tries again.
    }

    /** A receipt is its own rumor kind, sealed and wrapped for the friend only. */
    private suspend fun buildReceiptWrap(identity: NostrIdentity, peerPublicId: String, batch: DirectReceipts.Batch): Event {
        val tags: Array<Array<String>> = (DirectChatWire.tags(DirectChatPayload.Receipt(batch.level, batch.rumorIds)) + listOf(arrayOf("p", peerPublicId))).toTypedArray()
        val rumor: Event = rumorOf(identity, DirectChatWire.RECEIPT_KIND, tags, "", nowMillis() / MILLIS_PER_SECOND)
        return sealAndWrap(identity, rumor, setOf(peerPublicId)).single()
    }

    /** An unsigned rumor, as NIP-59 requires: its ID commits to the content but it carries no signature. */
    private fun rumorOf(identity: NostrIdentity, kind: Int, tags: Array<Array<String>>, content: String, createdAt: Long): Event {
        val id: String = EventHasher.hashId(identity.publicKeyHex, createdAt, kind, tags, content)
        return Event(id, identity.publicKeyHex, createdAt, kind, tags, content, "")
    }

    private suspend fun sealAndWrap(identity: NostrIdentity, rumor: Event, recipients: Set<String>): List<GiftWrapEvent> {
        val factory: NIP17Factory = NIP17Factory()
        val seals: NIP17Factory.SealsForWrapping = factory.createSeals(rumor, recipients, identity.signer)
        return seals.seals.map { factory.wrapSeal(it, seals.expirationDelta) }
    }

    private fun payloadOf(message: DirectMessageEntity): DirectChatPayload = when (message.kind) {
        DirectMessageKind.SPLIT -> DirectChatPayload.Split(message.text, message.amountMinor, message.currencyCode, message.isPaidBySender, shareMinor = message.shareMinor)
        DirectMessageKind.SPLIT_REQUEST -> DirectChatPayload.Split(message.text, message.amountMinor, message.currencyCode, message.isPaidBySender, needsApproval = true, shareMinor = message.shareMinor)
        DirectMessageKind.SETTLEMENT -> DirectChatPayload.Settlement(message.text, message.amountMinor, message.currencyCode)
        else -> DirectChatPayload.Message(message.text)
    }

    private companion object {
        const val MILLIS_PER_SECOND: Long = 1000L
    }
}
