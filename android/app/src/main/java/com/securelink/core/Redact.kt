package com.securelink.core

/**
 * Redação de URLs para logs/relatórios: nunca registrar path, query, fragmento,
 * userinfo ou tokens. Mantemos apenas scheme + host.
 */
object Redact {

    fun url(u: String?): String {
        if (u.isNullOrBlank()) return "<empty>"
        return try {
            val uri = java.net.URI(u)
            val scheme = uri.scheme ?: "?"
            val host = uri.host ?: "<invalid>"
            "$scheme://$host/<redacted>"
        } catch (_: Exception) {
            "<unparseable-url-redacted>"
        }
    }

    fun host(u: String?): String {
        if (u.isNullOrBlank()) return "<empty>"
        return try {
            java.net.URI(u)?.host ?: "<invalid>"
        } catch (_: Exception) {
            "<invalid>"
        }
    }
}
