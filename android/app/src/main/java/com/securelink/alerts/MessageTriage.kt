package com.securelink.alerts

import com.securelink.core.SecureLinkEngine
import com.securelink.core.UnicodeSafetyDetector
import com.securelink.core.Verdict
import java.net.URI
import java.text.Normalizer

object MessageTriage {
    internal const val MAX_CHARS = 4096
    private val accents = Regex("""\p{M}+""")
    private val pressure = Regex("""\b(urgente|urgencia|agora|imediatamente|ja|rapido|rapidinho|now|urgent|immediately|sem demora|em \d{1,2} minutos?)\b""")
    private val request = Regex("""\b(faz|faca|manda|mande|envia|envie|passa|passe|transfere|transfira|paga|pague|preciso|informe|informa|diga|digite|compartilhe|repassa|repasse|send|give|tell|enter)\b""")
    private val target = Regex("""\b(pix|codigos?|token|otp|codes?)\b""")

    fun isSuspicious(message: String): Boolean = inspect(message) {
        SecureLinkEngine.analyze(it).verdict != Verdict.SAFE
    }

    internal fun inspect(message: String, riskyOrigin: (String) -> Boolean): Boolean {
        val sample = message.take(MAX_CHARS)
        if (UnicodeSafetyDetector.inspect(sample).isNotEmpty() || advice(sample) != null) return true
        return UnicodeSafetyDetector.links(sample).any { link ->
            // Keep credentials, paths, fragments and query tokens out of engine diagnostics.
            val url = if (link.contains("://")) link else "https://$link"
            val uri = try { URI(url) } catch (_: java.net.URISyntaxException) { return@any true }
            val authority = uri.rawAuthority ?: return@any true
            if ('@' in authority || authority.length > 259) return@any true
            riskyOrigin("${uri.scheme}://$authority")
        }
    }

    enum class Advice { NEW_NUMBER, SCREEN, TRANSFER, URGENT }

    private val changedNumber = Regex("""\b(troquei de numero|mudei de numero|numero novo|novo numero|new number|changed my number)\b""")
    private val money = Regex("""\b(pix|dinheiro|transferencia|money|payment)\b""")
    private val transfer = Regex("""\b(faz|faca|manda|mande|envie|envia|transfira|transfere|pague|paga|send|transfer|move)\b""")
    private val remote = Regex("""\b(compartilhe|compartilha|compartilhar|share|mostre|instale|install)\b""")
    private val screen = Regex("""\b(tela|screen|acesso remoto|remote access)\b""")
    private val support = Regex("""\b(banco|bank|central|seguranca|suporte|support|antifraude)\b""")
    private val safeAccount = Regex("""\b(conta (?:de )?(?:seguranca|segura|protegida)|safe account|secure account)\b""")
    private val refusal = Regex("""\b(nao|nunca|jamais|do not|never|don t)(?: (?:em hipotese alguma|sob nenhuma circunstancia|por favor|under any circumstances|please|me|nos|deve|va|ever|deixe|precisa|mesmo|assim)){0,4} $""")
    private val spaces = Regex("""[^\p{L}\p{N}]+""")

    /** Examine a bounded neighbourhood, never concatenate conversations. */
    fun advice(sample: String): Advice? {
        val text = Normalizer.normalize(sample.take(16000), Normalizer.Form.NFKD)
            .replace(accents, "").lowercase().replace(spaces, " ")
        fun near(action: Regex, context: Regex?, subject: Regex): Boolean = action.findAll(text).any { match ->
            val start = match.range.first
            val end = match.range.last + 1
            !refusal.containsMatchIn(text.substring(maxOf(0, start - 100), start)) &&
                subject.containsMatchIn(text.substring(end, minOf(text.length, end + 70))) &&
                (context == null || context.containsMatchIn(text.substring(maxOf(0, start - 130), minOf(text.length, end + 120))))
        }
        return when {
            near(transfer, null, safeAccount) -> Advice.TRANSFER
            near(remote, support, screen) -> Advice.SCREEN
            near(transfer, changedNumber, money) -> Advice.NEW_NUMBER
            near(request, pressure, target) -> Advice.URGENT
            else -> null
        }
    }
}
