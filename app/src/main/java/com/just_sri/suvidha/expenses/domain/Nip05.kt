package com.just_sri.suvidha.expenses.domain

import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

internal object Nip05 {
    data class Address(val name: String, val domain: String)

    private val namePattern = Regex("[a-z0-9._-]{1,64}")
    private val domainPattern = Regex("([a-z0-9-]+\\.)+[a-z]{2,}")
    private val publicIdPattern = Regex("[0-9a-f]{64}")
    private const val MAX_RESPONSE_BYTES = 256L * 1024

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .callTimeout(10, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }

    /** Accepts "name@domain" (a bare "domain" means "_@domain"); returns null for anything else. */
    fun parseAddress(input: String): Address? {
        val text: String = input.trim().lowercase(Locale.ROOT).removePrefix("@")
        if (text.isEmpty() || ' ' in text) return null
        val name: String = if ('@' in text) text.substringBefore('@') else "_"
        val domain: String = if ('@' in text) text.substringAfter('@') else text
        if (!namePattern.matches(name) && name != "_") return null
        if (!domainPattern.matches(domain) || domain.length > 253) return null
        return Address(name, domain)
    }

    fun looksLikeAddress(input: String): Boolean = '@' in input.trim() && parseAddress(input) != null

    /** Pure parser, kept separate for tests: reads names[name] out of a nostr.json body. */
    fun parseResponse(body: String, name: String): String? {
        val names: JSONObject = runCatching { JSONObject(body).optJSONObject("names") }.getOrNull() ?: return null
        val key: String = names.optString(name, "").trim().lowercase(Locale.ROOT)
        return key.takeIf { publicIdPattern.matches(it) }
    }

    /** Returns the public ID, or throws an error whose message can be shown to the user. */
    suspend fun resolve(input: String): String = withContext(Dispatchers.IO) {
        val address: Address = parseAddress(input) ?: throw IllegalArgumentException("Enter a username like name@example.com.")
        val url: HttpUrl = HttpUrl.Builder().scheme("https").host(address.domain)
            .addPathSegments(".well-known/nostr.json").addQueryParameter("name", address.name).build()
        val body: String = try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) throw IllegalStateException("No username ${address.name}@${address.domain} was found.")
                response.body.source().let { source ->
                    source.request(MAX_RESPONSE_BYTES + 1)
                    if (source.buffer.size > MAX_RESPONSE_BYTES) throw IllegalStateException("The username service sent too much data.")
                    source.readUtf8()
                }
            }
        } catch (failure: java.io.IOException) {
            throw IllegalStateException("Could not reach ${address.domain}. Check your connection and try again.")
        }
        parseResponse(body, address.name) ?: throw IllegalStateException("No username ${address.name}@${address.domain} was found.")
    }
}
