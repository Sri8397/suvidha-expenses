package com.just_sri.suvidha.expenses.domain

/** Ranks names against a typed query. Every query character must appear in the name, in order. */
internal object Fuzzy {
    private const val SUBSTRING_BONUS = 1000
    private const val CONSECUTIVE_BONUS = 5

    /** Higher is better; null means the name does not match. An empty query matches everything with score 0. */
    fun score(query: String, name: String): Int? {
        val wanted: String = query.trim().lowercase()
        if (wanted.isEmpty()) return 0
        val text: String = name.lowercase()
        val at: Int = text.indexOf(wanted)
        if (at >= 0) return SUBSTRING_BONUS - at
        var matched = 0
        var score = 0
        var first = -1
        var previous = -2
        for ((index, char) in text.withIndex()) {
            if (matched < wanted.length && char == wanted[matched]) {
                if (first < 0) first = index
                score += if (index == previous + 1) CONSECUTIVE_BONUS else 1
                previous = index
                matched++
            }
        }
        return if (matched == wanted.length) score - first else null
    }

    /** Shortest public-key prefix that counts as a key search, so a few letters of a name do not match keys. */
    const val KEY_PREFIX_MIN: Int = 4

    /** True when [query] is the start of [key] (case-insensitive) and long enough to be a key search. */
    fun isKeyPrefix(query: String, key: String?): Boolean {
        val wanted: String = query.trim().lowercase()
        return wanted.length >= KEY_PREFIX_MIN && key?.lowercase()?.startsWith(wanted) == true
    }

    /** Name matches first (best first), then items whose public key starts with the query. */
    fun <T> rankByNameOrKey(query: String, items: List<T>, label: (T) -> String, key: (T) -> String?): List<T> =
        (rank(query, items, label) + items.filter { isKeyPrefix(query, key(it)) }).distinct()

    /** Matching items, best match first. Ties keep their original order. */
    fun <T> rank(query: String, items: List<T>, label: (T) -> String): List<T> =
        items.mapNotNull { item -> score(query, label(item))?.let { item to it } }
            .sortedByDescending { it.second }
            .map { it.first }
}
