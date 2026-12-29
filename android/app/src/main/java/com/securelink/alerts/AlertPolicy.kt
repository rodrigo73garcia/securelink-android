package com.securelink.alerts

/** Confined to the main thread, like NotificationListenerService callbacks on API 24+. */
internal class AlertPolicy {
    private val packages = setOf(
        "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.thoughtcrime.securesms"
    )
    private val recent = linkedMapOf<Int, Long>()
    var enabled = false
        set(value) {
            field = value
            if (!value) recent.clear()
        }

    fun accepts(source: String, canDisplay: () -> Boolean) = enabled && source in packages && canDisplay()

    fun first(fingerprint: Int, elapsedMs: Long): Boolean {
        recent.entries.removeAll { elapsedMs - it.value >= 60_000L }
        if (fingerprint in recent) return false
        if (recent.size >= 64) recent.remove(recent.keys.first())
        recent[fingerprint] = elapsedMs
        return true
    }
}
