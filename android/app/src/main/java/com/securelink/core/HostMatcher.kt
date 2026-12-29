package com.securelink.core

import com.google.common.net.InternetDomainName
import java.net.IDN
import java.net.URI
import java.text.Normalizer

internal object HostMatcher {
    fun baseDomain(host: String): String {
        val name = try {
            InternetDomainName.from(host)
        } catch (_: IllegalArgumentException) {
            return host // IP literal or invalid DNS name
        }
        return when {
            name.isUnderPublicSuffix -> name.topPrivateDomain().toString()
            name.hasPublicSuffix() -> name.toString()
            else -> name.parts().takeLast(2).joinToString(".") // unknown TLD: PSL default rule
        }
    }

    data class Authority(val host: String, val port: Int)

    fun authority(uri: URI): Authority? {
        val server = uri.rawAuthority?.substringAfterLast('@') ?: return null
        if (server.startsWith('[')) return Authority(uri.host ?: return null, uri.port)
        val port = if (':' in server) {
            server.substringAfter(':').toIntOrNull()?.takeIf { it in 0..65535 } ?: return null
        } else -1
        val raw = server.substringBefore(':').lowercase().removeSuffix(".")
        if (raw.isBlank() || raw.length > 253 || '%' in raw) return null
        val ascii = try {
            IDN.toASCII(raw, IDN.USE_STD3_ASCII_RULES or IDN.ALLOW_UNASSIGNED).lowercase()
        } catch (_: IllegalArgumentException) {
            return null
        }
        if (ascii.length > 253 || ascii.endsWith('.')) return null
        // Legacy IDNA can collapse distinct labels (e.g. ß -> ss). Never
        // promote a lossy mapping to a local reference.
        val host = if (raw.any { it.code > 127 } && !decode(ascii).equals(decode(raw), true)) raw else ascii
        return Authority(host, port)
    }

    private val lookalikes = mapOf(
        'а' to 'a', 'е' to 'e', 'о' to 'o', 'р' to 'p', 'с' to 'c', 'у' to 'y',
        'х' to 'x', 'і' to 'i', 'ј' to 'j', 'ѕ' to 's', 'ӏ' to 'l', 'к' to 'k',
        'α' to 'a', 'ο' to 'o', 'ρ' to 'p', 'ι' to 'i', 'κ' to 'k', 'χ' to 'x', 'ν' to 'v'
    )

    fun mixedLookalike(unicode: String): Boolean = unicode.split('.').any { label ->
        label.any { it in 'a'..'z' } && label.any { it in lookalikes }
    }

    fun decode(host: String): String = IDN.toUnicode(host, IDN.ALLOW_UNASSIGNED).lowercase()

    fun hasLookalike(label: String) = label.any { it in lookalikes }

    // Comparison only: never use this lossy form for references or blocking.
    fun skeleton(text: String): String = buildString {
        for (c in Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)) {
            if (c.isLetterOrDigit()) append(lookalikes[c] ?: c)
        }
    }
}
