package com.securelink.core

import org.junit.Assert.*
import org.junit.Test
import java.net.IDN

class HostMatcherTest {
    @Test fun registrableDomainIncludesBrazilPrivateWildcardAndExceptionRules() {
        for (domain in listOf("empresa.adv.br", "empresa.com.au", "loja.github.io", "cliente.pages.dev", "cidade.b.ck", "www.ck")) {
            assertEquals(domain, KotlinUrlAnalyzer.extractBaseDomain("login.$domain"))
        }
    }

    private fun analyze(url: String) = KotlinUrlAnalyzer.analyze(url)

    @Test fun onlyExactHostReceivesReferenceAndChecksStillRun() {
        val result = analyze("http://GITHUB.COM.:8080/")
        assertTrue(result.reasons.any { it.code == "official_domain" })
        assertEquals(Verdict.SUSPICIOUS, result.verdict)
        for (host in listOf("www.github.com", "x.github.com", "github.com.example", "github.com@café.example")) {
            assertFalse(host, analyze("https://$host").reasons.any { it.code == "official_domain" })
        }
    }

    @Test fun idnIsNotEvidenceByItself() {
        for (host in listOf("café.com.br", "são-paulo.adv.br", "例子.中国", "магазин.example", "loja.δοκιμή.example")) {
            for (form in listOf(host, IDN.toASCII(host))) {
                assertFalse(form, analyze("https://$form").hasHomograph)
            }
        }
    }

    @Test fun mixedScriptConfusableSurvivesUserinfoAndPunycode() {
        val fake = "pаypal.example" // Cyrillic а
        for (host in listOf(fake, IDN.toASCII(fake, IDN.ALLOW_UNASSIGNED))) {
            val result = analyze("https://github.com@$host:8080/")
            assertTrue(result.hasHomograph)
            assertTrue(result.reasons.any { it.code == "non_standard_port" })
            assertFalse(result.reasons.any { it.code == "official_domain" })
        }
    }

    private val fixtures = listOf(
        KotlinUrlAnalyzer.BrandEntry("Nubank", "nubank.com.br", listOf("nubank.com"), emptyList()),
        KotlinUrlAnalyzer.BrandEntry("Inter", "inter.co", emptyList(), emptyList()),
        KotlinUrlAnalyzer.BrandEntry("Apple", "apple.com", emptyList(), emptyList()),
        KotlinUrlAnalyzer.BrandEntry("BB", "bb.com.br", emptyList(), emptyList())
    )

    private fun inspect(host: String) = KotlinUrlAnalyzer.analyze("https://$host/", fixtures)

    @Test fun brandCanHideInTenantLabelOrSubdomain() {
        for (host in listOf("nubank.github.io", "nu-bank.example", "login-nub4nk.example.org",
            "nubank.outro.adv.br", "núbank.example", "nubank.com.br.example.org", "nubank.com.example.org")) {
            assertEquals(host, "Nubank", inspect(host).impersonatedBrand)
        }
        assertEquals("BB", inspect("bb-login.example").impersonatedBrand)
    }

    @Test fun wholeScriptImitationMustMatchBrand() {
        val fake = "аррӏе.example"
        for (host in listOf(fake, IDN.toASCII(fake, IDN.ALLOW_UNASSIGNED))) {
            assertTrue(host, inspect(host).hasHomograph)
            assertEquals("Apple", inspect(host).impersonatedBrand)
        }
    }

    @Test fun noIncidentalMatchesOrInheritedReferences() {
        for (host in listOf("internet.com.br", "internacional.example", "winter.example", "café.com.br",
            "www.nubank.com.br", "login.nubank.com", "hobby.example")) {
            val result = inspect(host)
            assertNull(host, result.impersonatedBrand)
            assertFalse(host, result.reasons.any { it.code == "official_domain" })
        }
    }
}
