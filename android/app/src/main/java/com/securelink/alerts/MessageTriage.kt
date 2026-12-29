package com.securelink.alerts

import com.securelink.core.SecureLinkEngine
import com.securelink.core.UnicodeSafetyDetector
import com.securelink.core.Verdict
import java.net.URI
import java.text.Normalizer

object MessageTriage {
    internal const val MAX_CHARS = 4096
    private val accents = Regex("""\p{M}+""")
    private val pressure = Regex("""\b(urgente|urgencia|agora|imediatamente|ja|rapido|rapidinho|sem demora|em \d{1,2} minutos?)\b""")
    private val request = Regex("""\b(faz|faca|manda|mande|envia|envie|passa|passe|transfere|transfira|paga|pague|preciso|informe|informa|diga|digite|compartilhe|repassa|repasse)\b""")
    private val target = Regex("""\b(pix|codigos?|token|otp)\b""")
    private val negative = Regex("""\b(nao|nunca|jamais)\s+(?:me\s+)?$""")

    fun isSuspicious(message: String): Boolean = inspect(message) {
        SecureLinkEngine.analyze(it).verdict != Verdict.SAFE
    }

    internal fun inspect(message: String, riskyOrigin: (String) -> Boolean): Boolean {
        val sample = message.take(MAX_CHARS)
        if (UnicodeSafetyDetector.inspect(sample).isNotEmpty() || pressuredRequest(sample)) return true
        return UnicodeSafetyDetector.links(sample).any { link ->
            // Keep credentials, paths, fragments and query tokens out of engine diagnostics.
            val url = if (link.contains("://")) link else "https://$link"
            val uri = try { URI(url) } catch (_: java.net.URISyntaxException) { return@any true }
            val authority = uri.rawAuthority ?: return@any true
            if ('@' in authority || authority.length > 259) return@any true
            riskyOrigin("${uri.scheme}://$authority")
        }
    }

    internal fun pressuredRequest(sample: String): Boolean {
        val text = Normalizer.normalize(sample, Normalizer.Form.NFD)
            .replace(accents, "").lowercase()
        return request.findAll(text).any { verb ->
            val start = verb.range.first
            val end = verb.range.last + 1
            !negative.containsMatchIn(text.substring(maxOf(0, start - 20), start)) &&
                target.containsMatchIn(text.substring(end, minOf(text.length, end + 70))) &&
                pressure.containsMatchIn(text.substring(maxOf(0, start - 100), minOf(text.length, end + 120)))
        }
    }
}
