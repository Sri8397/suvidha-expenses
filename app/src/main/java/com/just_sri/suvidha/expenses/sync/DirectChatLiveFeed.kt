package com.just_sri.suvidha.expenses.sync

import com.just_sri.suvidha.expenses.identity.NostrIdentity
import com.just_sri.suvidha.expenses.service.DirectChatInbox
import com.just_sri.suvidha.expenses.service.InboundDirectRumor
import com.vitorpamplona.quartz.nip01Core.core.Event
import com.vitorpamplona.quartz.nip01Core.relay.normalizer.NormalizedRelayUrl
import com.vitorpamplona.quartz.nip59Giftwrap.rumors.Rumor
import com.vitorpamplona.quartz.nip59Giftwrap.seals.SealEvent
import com.vitorpamplona.quartz.nip59Giftwrap.wraps.GiftWrapEvent
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

/** Seconds to look back: NIP-59 backdates gift wraps by up to two days, so a live filter must reach further back than "now". */
private const val LOOKBACK_SECONDS: Long = 3L * 24L * 60L * 60L
private const val INITIAL_LIMIT: Int = 100
private const val CHECK_INTERVAL_MS: Long = 10_000L
private const val RECONNECT_DELAY_MS: Long = 10_000L
private const val MILLIS_PER_SECOND: Long = 1000L

/**
 * While a chat is on screen: keeps a live subscription on every relay for gift wraps addressed to you, so messages and receipts arrive
 * within seconds. Every 10 seconds it sends anything queued (messages, receipts) and, if no relay connection is open, checks once instead.
 */
internal class DirectChatLiveFeed(
    private val relay: PeerSplitRelaySync,
    private val inbox: DirectChatInbox,
    private val publishPending: suspend () -> Unit,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val receiveLock: Mutex = Mutex()

    /** Runs until the caller is cancelled. */
    suspend fun run(identity: NostrIdentity): Unit = coroutineScope {
        val seenWrapIds: MutableSet<String> = ConcurrentHashMap.newKeySet()
        val openConnections: AtomicInteger = AtomicInteger(0)
        val filter: JSONObject = giftWrapFilter(identity.publicKeyHex)
        relay.relayUrls().forEach { url: NormalizedRelayUrl -> launch { keepSubscribed(url, filter, identity, seenWrapIds, openConnections) } }
        while (isActive) {
            delay(CHECK_INTERVAL_MS)
            quietly { publishPending() }
            if (openConnections.get() == 0) quietly { checkOnce(filter, identity, seenWrapIds) }
        }
    }

    private suspend fun keepSubscribed(url: NormalizedRelayUrl, filter: JSONObject, identity: NostrIdentity, seenWrapIds: MutableSet<String>, openConnections: AtomicInteger) {
        while (currentCoroutineContext().isActive) {
            var isOpen: Boolean = false
            quietly {
                relay.subscribe(url, filter, onOpen = { isOpen = true; openConnections.incrementAndGet() }) { event: Event -> handle(event, identity, seenWrapIds) }
            }
            if (isOpen) openConnections.decrementAndGet()
            delay(RECONNECT_DELAY_MS)
        }
    }

    private suspend fun checkOnce(filter: JSONObject, identity: NostrIdentity, seenWrapIds: MutableSet<String>) {
        relay.queryEach(filter).forEach { (_, events: List<Event>?) -> events?.forEach { handle(it, identity, seenWrapIds) } }
    }

    private suspend fun handle(event: Event, identity: NostrIdentity, seenWrapIds: MutableSet<String>) {
        if (!seenWrapIds.add(event.id)) return
        val wrap: GiftWrapEvent = event as? GiftWrapEvent ?: return
        val rumor: InboundDirectRumor = quietlyOrNull { unwrap(wrap, identity) } ?: return
        receiveLock.withLock { inbox.receive(rumor) }
    }

    /** Same checks as the full sync: addressed to you, valid seal, and the rumor's author signed the seal. */
    private suspend fun unwrap(wrap: GiftWrapEvent, identity: NostrIdentity): InboundDirectRumor? {
        if (wrap.recipientKeys().none { it == identity.publicKeyHex }) return null
        val seal: SealEvent = wrap.unwrapOrNull(identity.signer) as? SealEvent ?: return null
        if (!PeerSplitRelaySync.isValidNostrEvent(seal)) return null
        val rumor: Rumor = seal.unsealRumorThrowing(identity.signer)
        if (rumor.pubKey != seal.pubKey) return null
        val unsealed: Event = seal.unsealed(rumor)
        return if (unsealed.isDirectChatRumor()) unsealed.toInboundRumor() else null
    }

    private fun giftWrapFilter(publicKeyHex: String): JSONObject = JSONObject()
        .put("kinds", JSONArray().put(GiftWrapEvent.KIND))
        .put("#p", JSONArray().put(publicKeyHex))
        .put("since", nowMillis() / MILLIS_PER_SECOND - LOOKBACK_SECONDS)
        .put("limit", INITIAL_LIMIT)

    private suspend fun quietly(block: suspend () -> Unit): Unit {
        quietlyOrNull(block)
    }

    private suspend fun <T> quietlyOrNull(block: suspend () -> T): T? = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}
