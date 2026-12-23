package com.just_sri.suvidha.expenses.domain

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Shareable friend-invite links: https://<HOST>/invite/?id=<64-hex public ID>&name=<display name>.
 * The same address is served by the static site in `site/`, which sends people without the app to the Play Store.
 */
internal object InviteLink {
    const val HOST = "sri8397.github.io"
    const val PATH = "/invite/"
    private val publicIdPattern = Regex("[0-9a-f]{64}")

    data class Invite(val publicId: String, val name: String)

    fun build(publicId: String, name: String): String {
        val query: StringBuilder = StringBuilder("id=").append(publicId.lowercase())
        if (name.isNotBlank()) query.append("&name=").append(URLEncoder.encode(name.trim().take(MAX_NAME), "UTF-8"))
        return "https://$HOST$PATH?$query"
    }

    fun shareText(publicId: String, name: String): String =
        "Add me on Suvidha to split expenses: ${build(publicId, name)}"

    /** Returns the invite for a link, shared message, or referrer string, or null when it is not a valid invite. */
    fun parse(input: String?): Invite? {
        val text: String = input?.trim().orEmpty()
        if (text.isEmpty()) return null
        val urlCandidate: String? = when {
            text.contains("https://", ignoreCase = true) -> {
                val start: Int = text.indexOf("https://", ignoreCase = true)
                text.substring(start).substringBefore(' ').substringBefore('\n').trim()
            }
            text.contains("http://", ignoreCase = true) -> {
                val start: Int = text.indexOf("http://", ignoreCase = true)
                text.substring(start).substringBefore(' ').substringBefore('\n').trim()
            }
            text.contains("suvidha://", ignoreCase = true) -> {
                val start: Int = text.indexOf("suvidha://", ignoreCase = true)
                text.substring(start).substringBefore(' ').substringBefore('\n').trim()
            }
            else -> null
        }
        val query: String = if (urlCandidate != null) {
            val uri: URI = runCatching { URI(urlCandidate) }.getOrNull() ?: return null
            val isCustomScheme: Boolean = uri.scheme.equals("suvidha", ignoreCase = true) && uri.host.equals("invite", ignoreCase = true)
            if (!isCustomScheme) {
                if (!uri.scheme.equals("https", ignoreCase = true) || !uri.host.equals(HOST, ignoreCase = true)) return null
                if (!uri.path.orEmpty().trimEnd('/').equals(PATH.trimEnd('/'), ignoreCase = true)) return null
            }
            uri.rawQuery.orEmpty()
        } else text
        val params: Map<String, String> = query.split('&').mapNotNull { pair ->
            val key: String = pair.substringBefore('=', "").trim()
            if (key.isEmpty() || '=' !in pair) null else key to runCatching { URLDecoder.decode(pair.substringAfter('=').substringBefore(' ').substringBefore('\n'), "UTF-8") }.getOrDefault("")
        }.toMap()
        val id: String = params["id"]?.trim()?.lowercase().orEmpty()
        if (!publicIdPattern.matches(id)) return null
        return Invite(id, params["name"].orEmpty().filterNot { it.isISOControl() }.trim().take(MAX_NAME))
    }

    private const val MAX_NAME = NameLimits.PERSON_NAME
}
