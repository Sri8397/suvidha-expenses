package com.just_sri.suvidha.expenses.identity

import android.content.Context
import com.just_sri.suvidha.expenses.domain.Username
import com.just_sri.suvidha.expenses.sync.PeerSplitRelaySync
import com.vitorpamplona.quartz.nip01Core.core.Event
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Claims and looks up usernames on the user's relays. Uniqueness is best-effort; see [Username]. */
internal class UsernameService(
    context: Context,
    private val identityStore: NostrIdentityStore,
    private val relay: PeerSplitRelaySync,
    private val nowSeconds: () -> Long = { System.currentTimeMillis() / 1000 },
) {
    private val prefs = context.applicationContext.getSharedPreferences("expense_settings", Context.MODE_PRIVATE)

    sealed interface Availability {
        data object Available : Availability
        data object Mine : Availability
        data class Taken(val byPublicKey: String) : Availability
        data class Unknown(val reason: String) : Availability
    }

    private data class Lookup(val winner: Username.Claim?, val responded: Int, val total: Int) {
        val enough: Boolean get() = total > 0 && responded >= minOf(2, total)
    }

    fun current(): String? = prefs.getString(KEY_DISPLAY, null)

    /** When this phone first claimed its username, in epoch seconds, or null. */
    fun claimedAtSeconds(): Long? = prefs.getLong(KEY_CLAIMED_AT, 0L).takeIf { it > 0 }

    /**
     * Re-adopts a username claimed earlier with the same identity key, keeping its original claim time.
     * Publishing is marked due so the relays get the record again on the next resume.
     */
    fun restore(input: String, claimedAtSeconds: Long?) {
        val canonical: String = Username.canonical(input) ?: return
        prefs.edit().putString(KEY_DISPLAY, Username.clean(input)).putString(KEY_CANONICAL, canonical)
            .putLong(KEY_CLAIMED_AT, claimedAtSeconds?.takeIf { it > 0 } ?: nowSeconds()).putLong(KEY_PUBLISHED_AT, 0L).apply()
    }

    /** Forgets the claimed username and every pinned friend key on this device. */
    fun forget(): Unit {
        prefs.edit().remove(KEY_DISPLAY).remove(KEY_CANONICAL).remove(KEY_CLAIMED_AT).remove(KEY_PUBLISHED_AT).remove(KEY_PINS).apply()
    }

    suspend fun check(input: String): Availability {
        val canonical: String = Username.canonical(input) ?: return Availability.Unknown(Username.validationError(input) ?: "Invalid username.")
        val lookup: Lookup = lookup(canonical)
        if (!lookup.enough) return Availability.Unknown("Could not reach enough relays to check (${lookup.responded} of ${lookup.total}). Try again.")
        val winner: Username.Claim = lookup.winner ?: return Availability.Available
        return if (winner.pubKey == ownKey()) Availability.Mine else Availability.Taken(winner.pubKey)
    }

    /** Claims [input] for this phone's key. Throws with a user-readable message when it cannot. */
    suspend fun claim(input: String): String {
        val canonical: String = Username.canonical(input) ?: throw IllegalArgumentException(Username.validationError(input) ?: "Invalid username.")
        val display: String = Username.clean(input)
        when (val availability = check(input)) {
            is Availability.Taken -> throw IllegalStateException("@$display is already taken. Choose another.")
            is Availability.Unknown -> throw IllegalStateException(availability.reason)
            Availability.Available, Availability.Mine -> Unit
        }
        val previous: String? = prefs.getString(KEY_CANONICAL, null)
        val claimedAt: Long = if (previous == canonical) prefs.getLong(KEY_CLAIMED_AT, 0L).takeIf { it > 0 } ?: nowSeconds() else nowSeconds()
        publishClaim(canonical, display, claimedAt)
        if (previous != null && previous != canonical) runCatching { release(previous) }
        prefs.edit().putString(KEY_DISPLAY, display).putString(KEY_CANONICAL, canonical).putLong(KEY_CLAIMED_AT, claimedAt)
            .putLong(KEY_PUBLISHED_AT, nowSeconds()).apply()
        return display
    }

    /** Looks up a username and returns its public key. Throws with a user-readable message. */
    suspend fun resolve(input: String): String {
        val canonical: String = Username.canonical(input) ?: throw IllegalArgumentException(Username.validationError(input) ?: "Invalid username.")
        val lookup: Lookup = lookup(canonical)
        val winner: Username.Claim = lookup.winner
            ?: throw IllegalStateException(if (lookup.responded == 0) "Could not reach your relays. Check your connection and try again." else "Not found. No one has claimed @${Username.clean(input)}.")
        if (Username.pinConflict(pins()[canonical], winner.pubKey)) {
            throw IllegalStateException("@${winner.display} now points to a different key than the one you saved before. Confirm with them in person before adding.")
        }
        return winner.pubKey
    }

    /** Remembers which key a username belonged to when you added them, so a later change is flagged. */
    fun pin(input: String, publicKey: String) {
        val canonical: String = Username.canonical(input) ?: return
        val updated: JSONObject = JSONObject(prefs.getString(KEY_PINS, "{}") ?: "{}").put(canonical, publicKey)
        prefs.edit().putString(KEY_PINS, updated.toString()).apply()
    }

    /** The @username you saved for [publicKey] when adding them, if any. */
    fun usernameFor(publicKey: String): String? = pins().entries.firstOrNull { it.value == publicKey }?.key

    /** Re-publishes the claim every few weeks so relays that prune old events keep it. */
    suspend fun republishIfDue() {
        val canonical: String = prefs.getString(KEY_CANONICAL, null) ?: return
        val display: String = prefs.getString(KEY_DISPLAY, null) ?: return
        val claimedAt: Long = prefs.getLong(KEY_CLAIMED_AT, 0L).takeIf { it > 0 } ?: return
        if (nowSeconds() - prefs.getLong(KEY_PUBLISHED_AT, 0L) < REPUBLISH_SECONDS) return
        publishClaim(canonical, display, claimedAt)
        prefs.edit().putLong(KEY_PUBLISHED_AT, nowSeconds()).apply()
    }

    private fun pins(): Map<String, String> {
        val json = JSONObject(prefs.getString(KEY_PINS, "{}") ?: "{}")
        return json.keys().asSequence().associateWith { json.optString(it) }
    }

    private suspend fun ownKey(): String = withContext(Dispatchers.IO) { identityStore.getOrCreate().publicKeyHex }

    private suspend fun lookup(canonical: String): Lookup {
        val results = relay.queryEach(Username.filter(canonical))
        val now: Long = nowSeconds()
        val claims: List<Username.Claim> = results.flatMap { it.second.orEmpty() }.mapNotNull { event ->
            Username.toClaim(event.pubKey, event.id, event.kind, event.tags, event.content, event.createdAt, canonical, now)
        }
        return Lookup(Username.pickWinner(claims), results.count { it.second != null }, results.size)
    }

    private suspend fun publishClaim(canonical: String, display: String, claimedAt: Long) {
        publish(canonical, Username.claimContent(display, claimedAt))
    }

    private suspend fun release(canonical: String) {
        publish(canonical, Username.releaseContent())
    }

    private suspend fun publish(canonical: String, content: String) {
        val relays = relay.relayUrls().distinct()
        val event: Event = withContext(Dispatchers.IO) {
            identityStore.getOrCreate().signer.sign<Event>(nowSeconds(), Username.KIND, Username.tags(canonical), content)
        }
        val accepted: Int = relay.publishAcks(event, relays)
        val needed: Int = minOf(2, relays.size)
        if (needed == 0 || accepted < needed) {
            throw IllegalStateException("Could not save your username: $accepted of ${relays.size} relays accepted it. Try again.")
        }
    }

    private companion object {
        const val KEY_DISPLAY = "username_display"
        const val KEY_CANONICAL = "username_canonical"
        const val KEY_CLAIMED_AT = "username_claimed_at"
        const val KEY_PUBLISHED_AT = "username_published_at"
        const val KEY_PINS = "username_pins"
        const val REPUBLISH_SECONDS = 14L * 24 * 3600
    }
}
