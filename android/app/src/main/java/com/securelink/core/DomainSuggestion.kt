package com.securelink.core

import java.net.URI
import java.util.Locale

/** Extracts a review candidate, not a trust decision. Only the DNS host may leave this boundary. */
internal object DomainSuggestion {
    private val label = Regex("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?")
    private val topLevel = Regex("[a-z]{2,63}")
    private val reservedTlds = setOf("arpa", "alt", "example", "invalid", "internal", "lan", "local", "localhost", "onion", "test")
    private val reservedHosts = setOf("example.com", "example.net", "example.org")

    fun host(url: String): String? {
        if (url.length !in 1..4096) return null
        val address = runCatching { URI(url).parseServerAuthority() }.getOrNull() ?: return null
        if (address.scheme?.lowercase(Locale.ROOT) !in setOf("https", "http") ||
            address.rawUserInfo != null || address.port != -1) return null
        val rawHost = address.host ?: return null
        if (address.rawAuthority != rawHost || rawHost.length !in 1..253 || rawHost.any { it.code > 127 }) return null
        val host = rawHost.lowercase(Locale.ROOT)
        val labels = host.split('.')
        if (labels.size < 2 || !topLevel.matches(labels.last()) || labels.last() in reservedTlds ||
            labels.any { !label.matches(it) || it.startsWith("xn--") } ||
            reservedHosts.any { host == it || host.endsWith(".$it") }) return null
        return host
    }
}
