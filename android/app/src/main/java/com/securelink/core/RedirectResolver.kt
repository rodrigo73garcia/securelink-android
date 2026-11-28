package com.securelink.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL

/**
 * Redirect Shield (OPT-IN, acionado só pelo usuário no testador manual).
 *
 * Segue a cadeia de redirecionamentos HTTP SEM seguir automaticamente (cada hop é
 * inspecionado antes de conectar), com proteções contra SSRF:
 *  - bloqueia IPs privados/loopback/link-local/site-local/multicast (literal ou via DNS)
 *  - só permite esquemas http/https
 *  - sem cookies, sem cache compartilhado, UA genérico, timeouts curtos, leitura limitada
 *  - limite de hops, detecção de loop
 *  - cada hop passa pelo motor de análise local (SecureLinkEngine)
 *
 * Limitação documentada: a conexão pode re-resolver DNS (rebinding residual) — mitigado
 * validando TODOS os IPs retornados antes de conectar. Não desabilitamos TLS em hipótese alguma.
 */
data class RedirectHop(
    val url: String,
    val status: Int,
    val location: String?,
    val riskScore: Int,
    val verdict: Verdict,
    val note: String? = null
)

object RedirectResolver {

    private const val MAX_HOPS = 8
    private const val CONNECT_TIMEOUT_MS = 8000
    private const val READ_TIMEOUT_MS = 8000
    private const val MAX_BODY_READ = 64 * 1024
    private const val MAX_URL_LENGTH = 4096

    suspend fun resolve(startUrl: String): List<RedirectHop> = withContext(Dispatchers.IO) {
        val hops = mutableListOf<RedirectHop>()
        val visited = mutableSetOf<String>()
        var current = startUrl.trim()

        // valida/analisa o hop inicial
        fun analyzeHop(url: String): RedirectHop {
            val r = runCatching { SecureLinkEngine.analyze(url) }.getOrNull()
            return if (r != null) {
                RedirectHop(url, -1, null, r.riskScore, r.verdict)
            } else {
                RedirectHop(url, -1, null, 50, Verdict.SUSPICIOUS, "Falha ao analisar o endereço localmente")
            }
        }

        if (current.length > MAX_URL_LENGTH) {
            hops.add(analyzeHop(current).copy(note = "URL muito longa — análise local aplicada"))
            return@withContext hops
        }

        var first = true
        while (hops.size < MAX_HOPS) {
            val normalized = current
            if (!visited.add(normalized.lowercase())) {
                hops.add(analyzeHop(normalized).copy(note = "LOOP de redirecionamento detectado"))
                break
            }

            val uri = try { URI(normalized) } catch (_: Exception) {
                hops.add(analyzeHop(normalized).copy(note = "URL malformada"))
                break
            }
            val scheme = uri.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") {
                hops.add(analyzeHop(normalized).copy(note = "Esquema não permitido ($scheme) — não seguido"))
                break
            }

            // análise local do hop atual — se já está bloqueado, NUNCA conecta nele
            val analysis = analyzeHop(normalized)
            if (analysis.verdict == Verdict.BLOCKED) {
                hops.add(analysis.copy(note = "Destino bloqueado pelo motor local — conexão recusada"))
                break
            }

            // SSRF: valida TODOS os IPs do host antes de conectar
            val host = uri.host
            if (host.isNullOrBlank()) {
                hops.add(analysis.copy(note = "Host ausente"))
                break
            }
            val ssrfNote = checkHostBlocked(host)
            if (ssrfNote != null) {
                hops.add(analysis.copy(note = ssrfNote))
                break
            }

            // conecta SEM seguir redirect
            val conn = try {
                (URL(normalized).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", "SecureLink-RedirectCheck/1.0")
                    setRequestProperty("Accept", "*/*")
                    requestMethod = "HEAD"
                }
            } catch (e: Exception) {
                hops.add(analysis.copy(note = "Falha de conexão: ${e.message?.take(80)}"))
                break
            }

            val status: Int
            val location: String?
            try {
                status = conn.responseCode
                location = conn.getHeaderField("Location")
                // se HEAD falhou (405/501), tenta GET limitado
                if (status == 405 || status == 501) {
                    conn.disconnect()
                    val conn2 = (URL(normalized).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = CONNECT_TIMEOUT_MS
                        readTimeout = READ_TIMEOUT_MS
                        setRequestProperty("User-Agent", "SecureLink-RedirectCheck/1.0")
                        setRequestProperty("Range", "bytes=0-1023")
                        requestMethod = "GET"
                    }
                    try {
                        val st2 = conn2.responseCode
                        readLimited(conn2.inputStream)
                        hops.add(analysis.copy(status = st2, location = conn2.getHeaderField("Location")))
                        if (st2 in 300..399 && !conn2.getHeaderField("Location").isNullOrBlank()) {
                            current = URI(normalized).resolve(conn2.getHeaderField("Location")).toString()
                            first = false
                            conn2.disconnect()
                            continue
                        }
                        break
                    } catch (e: Exception) {
                        hops.add(analysis.copy(status = st2Safe(conn2), note = "Erro lendo resposta: ${e.message?.take(60)}"))
                        break
                    } finally {
                        conn2.disconnect()
                    }
                }
                hops.add(analysis.copy(status = status, location = location))
            } catch (e: Exception) {
                hops.add(analysis.copy(note = "Erro HTTP: ${e.message?.take(80)}"))
                break
            } finally {
                conn.disconnect()
            }

            if (status in 300..399 && !location.isNullOrBlank()) {
                val next = try { URI(normalized).resolve(location).toString() } catch (_: Exception) {
                    hops.add(analyzeHop(location).copy(note = "Location malformado — não seguido"))
                    break
                }
                if (next.length > MAX_URL_LENGTH) {
                    hops.add(analyzeHop(next).copy(note = "Próximo hop muito longo — interrompido"))
                    break
                }
                current = next
                first = false
            } else {
                break
            }
        }
        if (hops.size >= MAX_HOPS) hops.add(analyzeHop(current).copy(note = "Limite de $MAX_HOPS redirecionamentos atingido"))
        hops
    }

    private fun st2Safe(conn: HttpURLConnection): Int = try { conn.responseCode } catch (_: Exception) { -1 }

    private fun readLimited(stream: InputStream) {
        try {
            val buf = ByteArray(8192)
            var total = 0
            while (total < MAX_BODY_READ) {
                val n = stream.read(buf, 0, minOf(buf.size, MAX_BODY_READ - total))
                if (n < 0) break
                total += n
            }
        } catch (_: Exception) {
        } finally {
            try { stream.close() } catch (_: Exception) {}
        }
    }

    /** Retorna nota de bloqueio se o host for IP/internal, ou null se puder prosseguir. */
    private fun checkHostBlocked(host: String): String? {
        return try {
            // IP literal?
            val literal = host.removePrefix("[").removeSuffix("]")
            val addr = runCatching { InetAddress.getByName(literal) }.getOrNull()
            val addresses: List<InetAddress> = if (addr != null && isIpLiteral(literal)) listOf(addr)
            else InetAddress.getAllByName(host).toList()
            val bad = addresses.firstOrNull { isBlockedAddress(it) }
            if (bad != null) "Bloqueado: destino interno/privado (${bad.hostAddress}) — proteção contra SSRF"
            else null
        } catch (e: Exception) {
            "DNS falhou ou host inválido (${e.message?.take(60)})"
        }
    }

    private fun isIpLiteral(s: String): Boolean =
        s.contains(':') || (s.split('.').size == 4 && s.split('.').all { (it.toIntOrNull() ?: -1) in 0..255 })

    private fun isBlockedAddress(a: InetAddress): Boolean =
        a.isAnyLocalAddress || a.isLoopbackAddress || a.isLinkLocalAddress ||
            a.isSiteLocalAddress || a.isMulticastAddress
}
