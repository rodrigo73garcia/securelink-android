package com.securelink.core

/** Offline, code-point based checks for invisible Unicode in user supplied links/messages. */
object UnicodeSafetyDetector {
    enum class Kind { CONTROL, TAG, SELECTOR }

    data class Finding(val kind: Kind, val codePoint: Int)

    fun inspect(value: String): List<Finding> {
        val codePoints = IntArray(value.codePointCount(0, value.length)).also { out ->
            var pos = 0
            for (i in out.indices) {
                out[i] = value.codePointAt(pos)
                pos += Character.charCount(out[i])
            }
        }
        val findings = mutableListOf<Finding>()
        codePoints.forEachIndexed { index, codePoint ->
            val kind = when {
                codePoint == 0x200D && emoji(codePoints.getOrNull(index-1)) && emoji(codePoints.getOrNull(index+1)) -> null
                isControl(codePoint) -> Kind.CONTROL
                codePoint in 0xE0000..0xE007F -> Kind.TAG
                (codePoint in 0xFE00..0xFE0F || codePoint in 0xE0100..0xE01EF) &&
                    !(codePoint in 0xFE0E..0xFE0F && emoji(codePoints.getOrNull(index-1))) -> Kind.SELECTOR
                else -> null
            }
            if (kind != null) findings += Finding(kind, codePoint)
        }
        return findings
    }

    /** Visible notation is only for display, never for opening. */
    fun displayUrl(value: String): String = buildString {
        var i = 0
        while (i < value.length) {
            val cp = value.codePointAt(i)
            if (isControl(cp) || Character.getType(cp) == Character.FORMAT.toInt() ||
                cp in 0xFE00..0xFE0F || cp in 0xE0100..0xE01EF || Character.isSpaceChar(cp) || cp in 9..13) {
                append("[U+").append(cp.toString(16).uppercase().padStart(4, '0')).append(']')
            } else appendCodePoint(cp)
            i += Character.charCount(cp)
        }
    }

    private fun emoji(cp: Int?) = cp != null && (cp in 0x1F000..0x1FAFF || cp in 0x2600..0x27BF || cp in 0x2300..0x23FF)

    fun links(message: String): List<String> =
        Regex("""(?i)https?://\S+|\bwww\.\S+|\b[\p{L}\p{N}-]+(?:\.[\p{L}\p{N}-]+)*\.[\p{L}]{2,63}\b(?:/\S*)?""")
            .findAll(message).take(7).map { it.value.trimEnd('.', ',', ';', ')', ']', '}', '!', '?') }.toList()

    private fun isControl(codePoint: Int): Boolean =
        (codePoint in 0x0000..0x001F && codePoint != 0x0009 && codePoint != 0x000A && codePoint != 0x000D) ||
            codePoint in 0x007F..0x009F ||
            codePoint in 0x202A..0x202E || codePoint in 0x200E..0x200F || codePoint == 0x061C ||
            codePoint == 0x00AD || codePoint in 0x2061..0x2064 || codePoint == 0x200B || codePoint == 0x200C || codePoint == 0x200D ||
            codePoint == 0x2060 || codePoint == 0x2066 || codePoint == 0x2067 ||
            codePoint == 0x2068 || codePoint == 0x2069 || codePoint == 0xFEFF
}