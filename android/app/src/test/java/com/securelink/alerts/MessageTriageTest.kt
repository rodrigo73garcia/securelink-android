package com.securelink.alerts

import org.junit.Assert.*
import org.junit.Test

class MessageTriageTest {
    @Test fun urgentRequestsAreNotReceiptsOrSecurityReminders() {
        for (message in listOf("URGENTE, faz um Pix pra mim!", "Me passa o código do SMS agora",
                "Envie o codigo imediatamente", "Preciso de um pix agora")) {
            assertTrue(message, MessageTriage.isSuspicious(message))
        }
        for (message in listOf("Pix recebido agora", "Seu código expira em 5 minutos",
                "Nunca envie o código, mesmo com urgência", "Me manda um Pix amanhã",
                "Urgente: faça a compra", "Não faça Pix agora", "Olá 👩‍💻")) {
            assertFalse(message, MessageTriage.isSuspicious(message))
        }
    }

    @Test fun unicodeAndOfflineLinkVerdictsAreIndependentSignals() {
        assertTrue(MessageTriage.isSuspicious("olá\u200Bmundo"))
        val checked = mutableListOf<String>()
        assertTrue(MessageTriage.inspect("Veja https://ok.test/a?secret=1 e ruim.test!") {
            checked += it
            it == "https://ruim.test"
        })
        assertEquals(listOf("https://ok.test", "https://ruim.test"), checked)
        assertFalse(MessageTriage.inspect("https://ok.test") { false })
        assertTrue(MessageTriage.inspect("https://user:password@ok.test") { fail(); false })
        assertFalse(MessageTriage.inspect("a".repeat(4096) + "\u200B") { true })
    }
}
