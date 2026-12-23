package com.just_sri.suvidha.expenses.domain

import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure rules for relay usernames. A claim is a signed addressable Nostr event whose "d" tag is
 * "suvidha-username:<lowercase name>". Names are 3-20 characters of a-z, A-Z, 0-9 and _, and compare case-insensitively.
 * Relays do not enforce uniqueness, so every app applies the same winner rule: the earliest claim wins.
 */
internal object Username {
    const val KIND = 30078
    private const val D_PREFIX = "suvidha-username:"
    private const val MAX_CLOCK_SKEW_SECONDS = 300L
    private val pattern = Regex("[A-Za-z0-9_]{${NameLimits.USERNAME_MIN},${NameLimits.USERNAME_MAX}}")

    data class Claim(val pubKey: String, val claimedAt: Long, val display: String, val eventId: String)

    fun clean(input: String): String = input.trim().removePrefix("@")

    fun isValid(input: String): Boolean = pattern.matches(clean(input))

    fun canonical(input: String): String? = clean(input).takeIf { pattern.matches(it) }?.lowercase(Locale.ROOT)

    /** A message for the user, or null when the name is acceptable. */
    fun validationError(input: String): String? {
        val text: String = clean(input)
        return when {
            text.length < NameLimits.USERNAME_MIN -> "Use at least ${NameLimits.USERNAME_MIN} characters."
            text.length > NameLimits.USERNAME_MAX -> "Use at most ${NameLimits.USERNAME_MAX} characters."
            !pattern.matches(text) -> "Use only letters, numbers and _ (underscore)."
            else -> null
        }
    }

    fun dTag(canonical: String): String = D_PREFIX + canonical

    fun tags(canonical: String): Array<Array<String>> = arrayOf(arrayOf("d", dTag(canonical)))

    fun claimContent(display: String, claimedAt: Long): String =
        JSONObject().put("v", 1).put("name", display).put("claimed_at", claimedAt).toString()

    /** Replaces an earlier claim on relays; apps ignore it because the name no longer matches. */
    fun releaseContent(): String = JSONObject().put("v", 1).put("name", "").toString()

    fun filter(canonical: String): JSONObject = JSONObject()
        .put("kinds", JSONArray().put(KIND))
        .put("#d", JSONArray().put(dTag(canonical)))
        .put("limit", 50)

    /** Returns the claim when this (already signature-checked) event validly claims [canonical]. */
    fun toClaim(
        pubKey: String, eventId: String, kind: Int, tags: Array<Array<String>>, content: String,
        createdAt: Long, canonical: String, nowSeconds: Long,
    ): Claim? {
        if (kind != KIND) return null
        if (tags.none { it.size >= 2 && it[0] == "d" && it[1] == dTag(canonical) }) return null
        val json: JSONObject = runCatching { JSONObject(content) }.getOrNull() ?: return null
        val display: String = json.optString("name", "")
        if (canonical(display) != canonical) return null
        val claimedAt: Long = json.optLong("claimed_at", -1L)
        if (claimedAt <= 0L || claimedAt > createdAt || claimedAt > nowSeconds + MAX_CLOCK_SKEW_SECONDS) return null
        return Claim(pubKey, claimedAt, clean(display), eventId)
    }

    /** Earliest claim wins; equal times go to the lower public key so every phone agrees. */
    fun pickWinner(claims: List<Claim>): Claim? =
        claims.minWithOrNull(compareBy<Claim>({ it.claimedAt }, { it.pubKey }))

    fun pinConflict(pinnedKey: String?, resolvedKey: String): Boolean = pinnedKey != null && pinnedKey != resolvedKey
}
