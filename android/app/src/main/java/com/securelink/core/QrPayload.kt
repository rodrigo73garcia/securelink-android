package com.securelink.core

/**
 * Classificação segura de payloads de QR Code.
 * NUNCA executa ação automática: só classifica e descreve para o usuário confirmar.
 */
data class QrPayload(
    val type: Type,
    val raw: String,
    val url: String? = null,
    val title: String,
    val details: List<Pair<String, String>> = emptyList(),
    val warning: String? = null
) {
    enum class Type { URL, WIFI, PIX, OTPAUTH, SMS, TEL, MAILTO, TEXT }
}

object QrPayloadParser {

    private const val MAX_TEXT_DISPLAY = 600

    fun parse(raw0: String): QrPayload {
        val raw = raw0.trim()
        val lower = raw.lowercase()

        return when {
            lower.startsWith("http://") || lower.startsWith("https://") ->
                QrPayload(QrPayload.Type.URL, raw, url = raw,
                    title = "Link (URL)",
                    warning = "Será analisado pelo motor do SecureLink antes de qualquer abertura.")

            lower.startsWith("wifi:") -> parseWifi(raw)

            raw.startsWith("000201") && raw.length > 20 -> parsePixEmv(raw)

            lower.startsWith("otpauth://") ->
                QrPayload(QrPayload.Type.OTPAUTH, raw,
                    title = "Código de autenticação (OTP/2FA)",
                    warning = "Este QR registra um código de autenticação em dois fatores. NUNCA escaneie códigos OTP de terceiros: isso pode dar acesso à conta deles (ou ser golpe de vinculação). Não registre nem compartilhe.")

            lower.startsWith("smsto:") || lower.startsWith("sms:") || lower.startsWith("matmsg:") -> {
                val number = raw.substringAfter(':').substringBefore('?').substringBefore(':')
                QrPayload(QrPayload.Type.SMS, raw,
                    title = "Mensagem SMS",
                    details = listOf("Número" to number),
                    warning = "Não envie SMS automaticamente. Golpes usam SMS com códigos, cobranças falsas e links.")
            }

            lower.startsWith("tel:") ->
                QrPayload(QrPayload.Type.TEL, raw,
                    title = "Ligação telefônica",
                    details = listOf("Número" to raw.removePrefix("tel:").removePrefix("TEL:")),
                    warning = "Cuidado com números de suporte falsos (geralmente 0800). Prefira o número oficial no verso do cartão ou no site oficial.")

            lower.startsWith("mailto:") ->
                QrPayload(QrPayload.Type.MAILTO, raw,
                    title = "E-mail",
                    details = listOf("Endereço" to raw.removePrefix("mailto:").substringBefore('?')),
                    warning = "Não responda nem clique em links de e-mails inesperados.")

            else ->
                QrPayload(QrPayload.Type.TEXT, raw,
                    title = "Texto",
                    details = listOf("Conteúdo" to if (raw.length > MAX_TEXT_DISPLAY) raw.take(MAX_TEXT_DISPLAY) + "…" else raw))
        }
    }

    private fun parseWifi(raw: String): QrPayload {
        // WIFI:T:WPA;S:MinhaRede;P:senha;;
        val fields = raw.removePrefix("WIFI:").removeSuffix(";").split(";")
        fun field(key: String): String? =
            fields.firstOrNull { it.startsWith("$key:", ignoreCase = true) }
                ?.substringAfter(':')?.removeSuffix("\\;")?.replace("\\:", ":")?.replace("\\;", ";")
        val ssid = field("S") ?: "<não informado>"
        val security = field("T") ?: "nenhuma"
        val details = mutableListOf("Rede (SSID)" to ssid, "Segurança" to security)
        if (security.equals("nopass", ignoreCase = true) || security.isBlank()) {
            details.add("Senha" to "nenhuma (rede ABERTA)")
        }
        return QrPayload(
            QrPayload.Type.WIFI, raw,
            title = "Rede Wi-Fi",
            details = details,
            warning = "Conectar a uma rede Wi-Fi desconhecida ou aberta expõe seus dados (sites sem HTTPS, apps). Prefira redes confiáveis. O SecureLink NÃO conecta automaticamente."
        )
    }

    /** EMVCo / PIX estático: payload TLV começando com 000201. Valida CRC16-CCITT (campo 63). */
    private fun parsePixEmv(raw: String): QrPayload {
        val fields = mutableListOf<Pair<String, String>>()
        var crcOk: Boolean? = null
        try {
            // CRC é calculado sobre o payload + "6304"
            val crcMarker = raw.indexOf("6304")
            if (crcMarker > 0 && raw.length >= crcMarker + 8) {
                val base = raw.substring(0, crcMarker + 4)
                val expected = raw.substring(crcMarker + 4, crcMarker + 8)
                val computed = crc16Ccitt(base).toString(16).uppercase().padStart(4, '0')
                crcOk = computed == expected.uppercase()
            }
            var i = 0
            while (i + 4 <= raw.length) {
                val id = raw.substring(i, i + 2)
                val len = raw.substring(i + 2, i + 4).toIntOrNull() ?: break
                val value = raw.substring(i + 4, (i + 4 + len).coerceAtMost(raw.length))
                when (id) {
                    "00" -> fields.add("Formato" to value)
                    "26", "27", "28", "29", "30", "31", "32" -> fields.add("Conta do recebedor (ID $id)" to value)
                    "52" -> fields.add("Categoria do comerciante" to value)
                    "53" -> fields.add("Moeda" to value)
                    "54" -> fields.add("Valor" to value)
                    "58" -> fields.add("País" to value)
                    "59" -> fields.add("Nome do recebedor" to value)
                    "60" -> fields.add("Cidade" to value)
                    "62" -> fields.add("Dados adicionais" to value)
                    "63" -> fields.add("CRC" to value)
                    else -> fields.add("Campo $id" to value.take(80))
                }
                i += 4 + len
                if (len == 0) break
            }
            // procura URL embutida (alguns QR dinámicos incluyen URL de cobrança)
            val embeddedUrl = Regex("https?://[^\\s\"']+").find(raw)?.value
            if (embeddedUrl != null) fields.add("URL embutida" to embeddedUrl)
        } catch (_: Exception) {
            fields.add("Erro de leitura" to "payload malformado")
        }
        val details = fields.toMutableList()
        if (crcOk != null) details.add("Integridade (CRC16)" to if (crcOk) "válida" else "INVÁLIDA — QR adulterado?")
        return QrPayload(
            QrPayload.Type.PIX, raw,
            title = "Pagamento PIX (QR EMV)",
            details = details,
            warning = "Nome e CRC do QR NÃO provam quem é o recebedor. Antes de pagar, confirme o nome e o valor dentro do app do seu banco. O SecureLink NUNCA inicia pagamentos."
        )
    }

    /** CRC16-CCITT (EMV QRCPS): polinômio 0x1021, init 0xFFFF, sem reflexão. */
    private fun crc16Ccitt(data: String): Int {
        var crc = 0xFFFF
        for (b in data.toByteArray(Charsets.UTF_8)) {
            crc = crc xor (b.toInt() and 0xFF shl 8)
            repeat(8) {
                crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1
                crc = crc and 0xFFFF
            }
        }
        return crc
    }
}
