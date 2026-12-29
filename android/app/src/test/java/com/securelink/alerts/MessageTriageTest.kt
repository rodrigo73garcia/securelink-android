package com.securelink.alerts

import org.junit.Assert.*
import org.junit.Test

class MessageTriageTest {
    @Test fun distinguishesAdviceFromPressure() {
        for (example in listOf("Banco: nunca, em hipótese alguma, compartilhe sua tela",
            "Não   envie\nagora seu código", "Bank support: never under any circumstances share your screen",
            "Não, por favor, transfira para a conta segura")) assertNull(example, MessageTriage.advice(example))
        assertEquals(MessageTriage.Advice.URGENT, MessageTriage.advice("Não desligue. Envie o código agora"))
        assertEquals(MessageTriage.Advice.URGENT, MessageTriage.advice("Please send your code right now"))
        assertEquals(MessageTriage.Advice.SCREEN, MessageTriage.advice("Não desligue, compartilhe a tela com o banco"))
    }

    @Test fun recognizesImpersonationAndControlWithoutLinks() {
        for (s in listOf("Mãe, troquei de número. Faz um Pix para mim?", "Sou da central do banco, compartilhe sua tela", "Seu dinheiro está em risco, transfira para a conta segura", "Hi mom, new number. Send me money please", "Bank support: share your screen")) {
            assertTrue(s, MessageTriage.inspect(s) { false })
        }
        for (s in listOf("Troquei de número, pode salvar", "Banco: nunca compartilhe sua tela", "Na escola, compartilhe sua tela", "Não transfira para uma conta segura", "Mãe, número novo. Pix recebido", "Bank support: never share your screen")) {
            assertFalse(s, MessageTriage.inspect(s) { false })
        }
    }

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
