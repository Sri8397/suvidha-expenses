package com.just_sri.suvidha.expenses.domain

import java.util.Base64
import org.json.JSONArray
import org.json.JSONObject

/**
 * Public profile photos. Each size is a signed addressable Nostr event (same kind as usernames) from the owner's key,
 * so anyone who knows the key can fetch it. Empty content means the owner removed or stopped sharing the photo.
 */
internal object ProfilePhoto {
    const val KIND: Int = Username.KIND
    private const val VERSION: Int = 1
    private const val QUERY_LIMIT_PER_AUTHOR: Int = 4

    /** SMALL is for list rows (heavily compressed); LARGE is for the full-screen view (lightly compressed). */
    enum class Size(val dTag: String, val pixels: Int, val startQuality: Int, val maxBytes: Int) {
        SMALL("suvidha-avatar:small", 96, 60, 8_000),
        LARGE("suvidha-avatar:large", 384, 82, 40_000),
    }

    /** One fetched photo; [jpeg] is null when the owner removed it. */
    class Photo(val pubKey: String, val createdAt: Long, val jpeg: ByteArray?)

    fun tags(size: Size): Array<Array<String>> = arrayOf(arrayOf("d", size.dTag))

    fun content(jpeg: ByteArray?): String =
        JSONObject().put("v", VERSION).put("jpeg", jpeg?.let { Base64.getEncoder().encodeToString(it) }.orEmpty()).toString()

    fun filter(authors: List<String>, size: Size): JSONObject = JSONObject()
        .put("kinds", JSONArray().put(KIND))
        .put("authors", JSONArray(authors.distinct()))
        .put("#d", JSONArray().put(size.dTag))
        .put("limit", authors.distinct().size * QUERY_LIMIT_PER_AUTHOR)

    /** The photo in this (already signature-checked) event, or null when it is not a photo of [size]. */
    fun parse(pubKey: String, kind: Int, tags: Array<Array<String>>, content: String, createdAt: Long, size: Size): Photo? {
        if (kind != KIND || tags.none { it.size >= 2 && it[0] == "d" && it[1] == size.dTag }) return null
        val encoded: String = runCatching { JSONObject(content).optString("jpeg", "") }.getOrNull() ?: return null
        if (encoded.isEmpty()) return Photo(pubKey, createdAt, null)
        val bytes: ByteArray = runCatching { Base64.getDecoder().decode(encoded) }.getOrNull() ?: return null
        return if (bytes.size > size.maxBytes) null else Photo(pubKey, createdAt, bytes)
    }

    /** Newest photo per key, since relays may return older versions too. */
    fun latestByAuthor(photos: List<Photo>): Map<String, Photo> =
        photos.groupBy { it.pubKey }.mapValues { (_, list: List<Photo>) -> list.maxBy { it.createdAt } }
}
