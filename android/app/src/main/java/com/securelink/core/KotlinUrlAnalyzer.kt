package com.securelink.core

import android.content.Context
import android.util.Log
import org.json.JSONArray
import java.net.URI

/**
 * Motor de análise de URLs 100% em Kotlin.
 * Implementa: homógrafos IDN, typosquatting, combosquatting, blocklist local e marcas oficiais (ver assets/brands/br.json).
 */
object KotlinUrlAnalyzer {

    private const val TAG = "KotlinUrlAnalyzer"

    @Volatile
    private var initialized = false
    private var brands: List<BrandEntry> = emptyList()
    private var blocklist: Set<String> = emptySet()
    private var suspiciousTlds: Set<String> = emptySet()
    private var phishingKeywords: Set<String> = emptySet()

    private val SUFFIXES_TO_STRIP = listOf(
        "oficial", "official", "promo", "promocao", "oferta", "ofertas",
        "loja", "shop", "store", "online", "seguro", "segura", "sac",
        "atendimento", "suporte", "cliente", "clientes", "verifica",
        "verificacao", "login", "acesso", "cadastro", "atualiza",
        "atualizacao", "digital", "pay", "app", "club", "vip", "br"
    )

    private val TRUSTED_COMMON_DOMAINS = setOf(
        "github.com", "githubusercontent.com", "gitlab.com", "bitbucket.org",
        "wikipedia.org", "wikimedia.org", "globo.com", "g1.globo.com",
        "uol.com.br", "folha.uol.com.br", "terra.com.br", "estadao.com.br",
        "r7.com", "ig.com.br", "cnnbrasil.com.br", "bbc.com",
        "linkedin.com", "x.com", "twitter.com", "tiktok.com", "reddit.com",
        "twitch.tv", "discord.com", "discord.gg", "stackoverflow.com",
        "mozilla.org", "firefox.com", "duckduckgo.com", "brave.com",
        "mercadopago.com.br", "mercadopago.com", "shopee.com.br",
        "aliexpress.com", "shein.com", "booking.com", "airbnb.com.br",
        "airbnb.com", "gov.br"
    )

    data class BrandEntry(
        val name: String,
        val officialDomain: String,
        val altDomains: List<String>,
        val keywords: List<String>
    )

    data class Result(
        val riskScore: Int,
        val verdict: Verdict,
        val reasons: List<Reason>,
        val impersonatedBrand: String?,
        val officialDomain: String?,
        val hasHomograph: Boolean,
        val domainAgeDays: Int?
    )

    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        try {
            val brandsJson = context.assets.open("brands/br.json").bufferedReader().use { it.readText() }
            val brandsArray = JSONArray(brandsJson)
            brands = (0 until brandsArray.length()).map { i ->
                val b = brandsArray.getJSONObject(i)
                val altArr = b.optJSONArray("alt_domains")
                val alts = if (altArr != null) {
                    (0 until altArr.length()).map { altArr.getString(it).lowercase() }
                } else {
                    emptyList()
                }
                val kwArr = b.optJSONArray("keywords")
                val kws = if (kwArr != null) {
                    (0 until kwArr.length()).map { kwArr.getString(it) }
                } else {
                    emptyList()
                }
                BrandEntry(
                    name = b.getString("name"),
                    officialDomain = b.getString("official_domain").lowercase(),
                    altDomains = alts,
                    keywords = kws
                )
            }

            val tldsJson = context.assets.open("config/suspicious_tlds.json").bufferedReader().use { it.readText() }
            val tldsArray = JSONArray(tldsJson)
            suspiciousTlds = (0 until tldsArray.length()).map { tldsArray.getString(it).lowercase() }.toSet()

            val kwJson = context.assets.open("config/phishing_keywords.json").bufferedReader().use { it.readText() }
            val kwArray = JSONArray(kwJson)
            phishingKeywords = (0 until kwArray.length()).map { kwArray.getString(it).lowercase() }.toSet()

            // Carrega blocklist em cache local se existir
            val cachedBlocklist = context.filesDir.resolve("blocklist.txt")
            if (cachedBlocklist.exists()) {
                val lines = cachedBlocklist.readLines()
                    .map { it.trim().lowercase() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                    .toSet()
                if (lines.isNotEmpty()) {
                    blocklist = lines
                }
            }

            initialized = true
            Log.d(TAG, "Inicializado: ${brands.size} marcas, ${suspiciousTlds.size} TLDs, ${blocklist.size} bloqueados")
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao carregar assets: ${e.message}")
        }
    }

    fun loadBlocklist(domains: Set<String>) {
        blocklist = domains
        Log.d(TAG, "Blocklist carregada: ${domains.size} domínios")
    }

    fun analyze(rawUrl: String): Result = analyze(rawUrl, brands)

    internal fun analyze(rawUrl: String, brands: List<BrandEntry>): Result {
        val url = BrowserHelper.normalizeUrl(rawUrl)
        val reasons = mutableListOf<Reason>()
        var riskScore = 0
        var impersonatedBrand: String? = null
        var officialDomain: String? = null
        var hasHomograph = false

        // Invisible Unicode is checked offline by code point. Emoji and ordinary
        // non-ASCII letters are intentionally ignored to avoid false alarms.
        UnicodeSafetyDetector.inspect(rawUrl).groupBy { it.kind }.forEach { (kind, items) ->
            val codePoints = items.distinctBy { it.codePoint }.take(8).joinToString(", ") { "U+%04X".format(it.codePoint) }
            val code = when (kind) {
                UnicodeSafetyDetector.Kind.CONTROL -> "unicode_control"
                UnicodeSafetyDetector.Kind.TAG -> "unicode_tag"
                UnicodeSafetyDetector.Kind.SELECTOR -> "unicode_selector"
            }
            val severity = if (kind == UnicodeSafetyDetector.Kind.CONTROL) Severity.CRITICAL else Severity.WARNING
            riskScore += if (kind == UnicodeSafetyDetector.Kind.CONTROL) 55 else 25
            reasons += Reason(code, "Caractere Unicode invisível detectado ($codePoints)", severity)
        }

        try {
            val uri = URI(url)
            val authority = HostMatcher.authority(uri) ?: return Result(
                100, Verdict.BLOCKED, listOf(Reason("invalid_url", "URL inválida ou malformada", Severity.CRITICAL)),
                null, null, false, null
            )
            val host = authority.host
            val unicodeHost = HostMatcher.decode(host)
            val domain = extractBaseDomain(host)
            val sld = domain.substringBefore(".")

            val reference = isReferenceHost(host, brands)
            val typoResult = if (reference) null else checkTyposquatting(domain, host, brands)

            // 1. Verifica homógrafos / IDN (checa tanto o host bruto quanto o decodificado)
            val homographResult = checkHomograph(host, unicodeHost, typoResult?.lookalike == true)
            if (homographResult != null) {
                hasHomograph = true
                riskScore += 60
                reasons.add(Reason("homograph", homographResult, Severity.CRITICAL))
            }

            // 2. Verifica blocklist local
            if (isInBlocklist(domain) || isInBlocklist(host)) {
                riskScore += 75
                reasons.add(Reason("blocklist", "Domínio presente em lista de phishing conhecida", Severity.CRITICAL))
            }

            // A reference is not a verdict: continue with the URL checks.
            if (reference) reasons.add(Reason("official_domain", "Referência local", Severity.INFO))

            // 4. Typosquatting / combosquatting contra marcas brasileiras e globais
            if (typoResult != null) {
                riskScore += 55
                impersonatedBrand = typoResult.brandName
                officialDomain = typoResult.officialDomain
                reasons.add(Reason("typosquatting", typoResult.message, Severity.CRITICAL))
            }

            // 5. TLD suspeito
            val tld = host.substringAfterLast('.')
            if (suspiciousTlds.contains(tld)) {
                riskScore += 20
                reasons.add(Reason("suspicious_tld", "Extensão de domínio frequentemente usada em golpes (.$tld)", Severity.WARNING))
            }

            // 6. IP direto como hostname
            if (host.matches(Regex("^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$"))) {
                riskScore += 45
                reasons.add(Reason("ip_host", "Usa endereço IP direto em vez de nome de domínio", Severity.WARNING))
            }

            // 7. @ na URL (técnica de ofuscação de destino)
            if (url.substringBefore("?").contains("@")) {
                riskScore += 40
                reasons.add(Reason("at_symbol", "Contém '@' que pode enganar sobre o destino real", Severity.CRITICAL))
            }

            // 8. Keywords de phishing apenas no host/subdomínio ou combinadas no path
            val hostMatches = phishingKeywords.filter { kw ->
                kw.length >= 4 && host.contains(kw)
            }
            if (hostMatches.isNotEmpty()) {
                riskScore += 20
                reasons.add(
                    Reason(
                        "phishing_keywords",
                        "Domínio contém termos comuns em golpes: ${hostMatches.take(3).joinToString(", ")}",
                        Severity.WARNING
                    )
                )
            }

            // 9. Muitos subdomínios aninhados
            val subdomainCount = host.count { it == '.' } - domain.count { it == '.' }
            if (subdomainCount > 3) {
                riskScore += 15
                reasons.add(Reason("many_subdomains", "Muitos subdomínios aninhados ($subdomainCount níveis)", Severity.INFO))
            }

            // 10. URL extremamente longa
            if (url.length > 220) {
                riskScore += 5
                reasons.add(Reason("long_url", "URL muito longa (${url.length} caracteres)", Severity.INFO))
            }

            // 11. Porta não padrão (ex.: :8080, :8443) — comum em páginas de golpe
            val port = authority.port
            if (port != -1 && port != 80 && port != 443) {
                riskScore += 15
                reasons.add(Reason("non_standard_port", "Usa porta incomum (:$port)", Severity.WARNING))
            }

            // 12. IPv6 literal como hostname
            if (host.startsWith("[") || host.contains(":")) {
                riskScore += 45
                reasons.add(Reason("ipv6_host", "Usa endereço IPv6 direto em vez de nome de domínio", Severity.WARNING))
            }

            // 13. HTTP sem criptografia em link não oficial
            if (uri.scheme?.lowercase() == "http") {
                riskScore += 15
                reasons.add(Reason("cleartext_http", "Conexão sem criptografia (HTTP)", Severity.WARNING))
            }

            // 14. Muitos hífens no nome do domínio (ex.: banco-seguro-online.com)
            if (sld.count { it == '-' } >= 3) {
                riskScore += 10
                reasons.add(Reason("many_hyphens", "Nome do domínio com muitos hífens: $sld", Severity.INFO))
            }

            // 15. Termos de golpe no CAMINHO da URL em host que não é domínio oficial
            val pathAndQuery = (uri.path ?: "") + "?" + (uri.query ?: "")
            val pathKw = phishingKeywords.filter { kw -> kw.length >= 4 && pathAndQuery.lowercase().contains(kw) }
            if (pathKw.isNotEmpty()) {
                riskScore += 20
                reasons.add(
                    Reason(
                        "phishing_keywords_in_path",
                        "O endereço da página contém termos comuns em golpes: ${pathKw.take(3).joinToString(", ")}",
                        Severity.WARNING
                    )
                )
            }

            // 16. Encurtador de URL conhecido (destino real exige seguir o redirect)
            val shorteners = setOf("bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly", "cutt.ly", "rb.gy", "shorturl.at")
            if (shorteners.any { host == it || host.endsWith(".$it") }) {
                riskScore += 10
                reasons.add(Reason("url_shortener", "Link encurtado — o destino real aparece só após o redirecionamento", Severity.INFO))
            }

        } catch (e: Exception) {
            Log.e(TAG, "Falha na análise local")
            riskScore += 40
            reasons.add(Reason("parse_error", "Não foi possível validar o formato da URL", Severity.WARNING))
        }

        // Hidden tag/selector characters are never treated as harmless just
        // because their numeric contribution is below the suspicious threshold.
        if (reasons.any { it.code == "unicode_tag" || it.code == "unicode_selector" }) {
            riskScore = maxOf(riskScore, 30)
        }
        riskScore = riskScore.coerceIn(0, 100)
        val verdict = when {
            riskScore >= 70 -> Verdict.BLOCKED
            riskScore >= 30 -> Verdict.SUSPICIOUS
            else -> Verdict.SAFE
        }

        if (verdict == Verdict.SAFE && reasons.isEmpty()) {
            reasons.add(Reason("ok", "Nenhum sinal de golpe detectado", Severity.INFO))
        }

        return Result(riskScore, verdict, reasons, impersonatedBrand, officialDomain, hasHomograph, null)
    }

    internal fun hasLocalList() = blocklist.isNotEmpty()

    private fun isReferenceHost(host: String, brands: List<BrandEntry>): Boolean = host in TRUSTED_COMMON_DOMAINS ||
        brands.any { host == it.officialDomain || host in it.altDomains }

    private fun isInBlocklist(domain: String): Boolean {
        if (blocklist.isEmpty()) return false
        var d = domain
        while (d.contains(".")) {
            if (blocklist.contains(d)) return true
            d = d.substringAfter(".")
        }
        return blocklist.contains(d)
    }

    private fun checkHomograph(host: String, unicodeHost: String, brandLookalike: Boolean): String? {
        if (!brandLookalike && !HostMatcher.mixedLookalike(unicodeHost)) return null
        if (host.contains("xn--")) {
            return "Domínio usa codificação internacional Punycode ($unicodeHost) — técnica clássica para falsificar endereços reais"
        }

        val nonAscii = unicodeHost.filter { it.code > 127 }
        if (nonAscii.isNotEmpty()) {
            val scripts = mutableSetOf<String>()
            nonAscii.forEach { c ->
                when (c.code) {
                    in 0x0400..0x04FF -> scripts.add("cirílico")
                    in 0x0370..0x03FF -> scripts.add("grego")
                    in 0x0600..0x06FF -> scripts.add("árabe")
                    in 0x0900..0x097F -> scripts.add("devanagari")
                    else -> scripts.add("não-latino")
                }
            }
            return "Endereço contém caracteres falsos (${scripts.joinToString(", ")}): '${nonAscii.take(5)}' — golpe de homógrafo"
        }

        return null
    }

    private data class TypoMatch(
        val brandName: String,
        val officialDomain: String,
        val message: String,
        val lookalike: Boolean = false
    )

    private fun checkTyposquatting(domain: String, fullHost: String, brands: List<BrandEntry>): TypoMatch? {
        if (brands.isEmpty() || ':' in fullHost) return null
        // Only inspect the registrant and its subdomains, not the hosting provider.
        val labels = fullHost.split('.').take(fullHost.count { it == '.' } - domain.count { it == '.' } + 1)
        val candidates = labels.map { HostMatcher.decode(it) }.map { label ->
            val clean = HostMatcher.skeleton(label)
            val folded = normalizeLeet(clean)
            Candidate(label, clean, folded, stripSuspiciousSuffixes(folded))
        }
        var fuzzy: TypoMatch? = null
        for (brand in brands) {
            val roots = brand.altDomains + brand.officialDomain
            if (roots.any { fullHost == it || fullHost.endsWith(".$it") }) continue
            if (roots.any { ".$fullHost.".contains(".$it.") }) {
                return TypoMatch(
                    brand.name,
                    brand.officialDomain,
                    "Usa '${brand.officialDomain}' como subdomínio de outro site — golpe comum"
                )
            }
            val tokens = setOf(HostMatcher.skeleton(brand.officialDomain.substringBefore('.')),
                HostMatcher.skeleton(brand.name))
            for (token in tokens) {
                if (token.length < 2) continue
                for (candidate in candidates) {
                    val (label, clean, folded, stripped) = candidate
                    val match = when {
                        token.length < 4 -> SUFFIXES_TO_STRIP.any { clean == token + it || clean == it + token }
                        clean == token || stripped == token || folded == token -> true
                        token.length >= 6 -> clean.contains(token) || folded.contains(token)
                        else -> token in label.split('-')
                    }
                    if (match) {
                        val message = if (folded == token && clean != token) {
                            "Domínio '$domain' substitui letras por números/símbolos para imitar ${brand.name} (${brand.officialDomain})"
                        } else {
                            "Domínio '$domain' usa o nome '${brand.name}', mas não é o site oficial (${brand.officialDomain})"
                        }
                        return TypoMatch(brand.name, brand.officialDomain, message, HostMatcher.hasLookalike(label))
                    }
                }
                // Avoid incidental edits in short words; prefer any exact match to a near match.
                val root = candidates.last()
                if (fuzzy != null || token.length < 6 || root.label.any { it.code > 127 }) continue
                val maxDist = if (token.length >= 9) 2 else 1
                if (setOf(root.folded, root.stripped).any {
                        kotlin.math.abs(it.length - token.length) <= maxDist && levenshtein(it, token) <= maxDist
                    }) {
                    fuzzy = TypoMatch(
                        brand.name,
                        brand.officialDomain,
                        "Domínio '$domain' é visualmente muito parecido com '${brand.officialDomain}' — possível golpe imitando ${brand.name}"
                    )
                }
            }
        }
        return fuzzy
    }

    private data class Candidate(val label: String, val clean: String, val folded: String, val stripped: String)

    private fun stripSuspiciousSuffixes(sld: String): String {
        var current = sld
        var changed = true
        while (changed && current.length > 4) {
            changed = false
            for (suffix in SUFFIXES_TO_STRIP) {
                if (current.endsWith(suffix) && current.length - suffix.length >= 4) {
                    current = current.removeSuffix(suffix)
                    changed = true
                    break
                }
                if (current.startsWith(suffix) && current.length - suffix.length >= 4) {
                    current = current.removePrefix(suffix)
                    changed = true
                    break
                }
            }
        }
        return current
    }

    private fun normalizeLeet(input: String): String {
        return input
            .replace('0', 'o')
            .replace('1', 'l')
            .replace('3', 'e')
            .replace('4', 'a')
            .replace('5', 's')
            .replace('7', 't')
            .replace("rn", "m")
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
            }
        }
        return dp[a.length][b.length]
    }

    internal fun extractBaseDomain(host: String): String = HostMatcher.baseDomain(host)
}
