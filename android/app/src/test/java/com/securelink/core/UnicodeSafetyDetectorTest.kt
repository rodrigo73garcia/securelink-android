package com.securelink.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnicodeSafetyDetectorTest {
    @Test
    fun emojiAndVariationSelectorAreNotFlaggedAsEmojiAlarm() {
        assertTrue(UnicodeSafetyDetector.inspect("Oferta 🛡️").isEmpty())
    }

    @Test
    fun controlsTagsAndSelectorsAreFoundByCodePoint() {
        val findings = UnicodeSafetyDetector.inspect("https://exa\u0000mple.com\uDB40\uDC01\uDB40\uDD00")
        assertTrue(findings.any { it.kind == UnicodeSafetyDetector.Kind.CONTROL })
        assertTrue(findings.any { it.kind == UnicodeSafetyDetector.Kind.TAG })
        assertTrue(findings.any { it.kind == UnicodeSafetyDetector.Kind.SELECTOR })
    }

    @Test
    fun brazilianTwoLevelDomainUsesFinalBrAndPreviousLabel() {
        assertEquals("example.com.br", KotlinUrlAnalyzer.extractBaseDomain("login.example.com.br"))
        assertEquals("example.co.uk", KotlinUrlAnalyzer.extractBaseDomain("login.example.co.uk"))
    }

    @Test fun visibleControls() {
        assertEquals("a[U+202E]b[U+E0061]", UnicodeSafetyDetector.displayUrl("a\u202Eb\uDB40\uDC61"))
    }

    @Test fun inspectWholeMessage() {
        val sample = "Bom dia" + "\u200B".repeat(100)
        assertEquals(100, UnicodeSafetyDetector.inspect(sample).size)
        assertTrue(UnicodeSafetyDetector.inspect("👨‍👩‍👧‍👦").isEmpty())
        assertEquals(1, UnicodeSafetyDetector.inspect("Oi\u202E").size)
        assertEquals(90, UnicodeSafetyDetector.inspect("Oi" + "\uDB40\uDC61".repeat(90)).size)
        assertEquals(2, UnicodeSafetyDetector.links("Veja https://a.example e www.b.example.").size)
        assertEquals(0, UnicodeSafetyDetector.links(sample).size)
    }
}
