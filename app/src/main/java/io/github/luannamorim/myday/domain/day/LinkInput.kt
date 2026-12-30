package io.github.luannamorim.myday.domain.day

import java.net.URI
import java.net.URISyntaxException

/** The optional link of an activity, as the user types it. */
object LinkInput {
    private val scheme = Regex("""^([A-Za-z][A-Za-z0-9+.\-]*)://.+""")
    private val refused = setOf("file", "content", "intent", "javascript", "data", "android-app")

    /** Blank is valid: the link is optional. */
    fun isValid(text: String): Boolean = text.isBlank() || normalize(text) != null

    /** The link to store: "https://" is added when missing. Null when blank or not something we can open. */
    fun normalize(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        val url = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        val name = scheme.matchEntire(url)?.groupValues?.get(1)?.lowercase() ?: return null
        if (name in refused) return null
        // "javascript:alert(1)" became "https://javascript:alert(1)": the host/port check below rejects it.
        if (name == "http" || name == "https") {
            val host = try {
                URI(url).host
            } catch (_: URISyntaxException) {
                null
            }
            if (host.isNullOrEmpty()) return null
        }
        return url
    }

    /** Short text for the card: the site's host, or the app scheme. */
    fun label(link: String): String {
        val host = runCatching { URI(link) }.getOrNull()?.takeIf { it.scheme == "http" || it.scheme == "https" }?.host
        return host?.removePrefix("www.") ?: link.substringBefore("://")
    }
}
