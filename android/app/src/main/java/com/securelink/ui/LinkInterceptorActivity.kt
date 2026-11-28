package com.securelink.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import com.securelink.core.BrowserHelper
import com.securelink.core.Redact
import com.securelink.core.SecureLinkEngine
import com.securelink.core.Verdict

/**
 * Activity invisível (transparente, sem UI) que intercepta links http/https quando o
 * SecureLink está como navegador padrão.
 *
 * - Link SEGURO (score < 30): redireciona direto para o navegador real do usuário,
 *   sem mostrar nenhuma tela (o app não aparece).
 * - Link SUSPEITO/BLOQUEADO: abre a VerdictActivity em pop-up pedindo confirmação.
 *
 * Segurança: só aceita esquemas http/https; qualquer outro esquema é recusado.
 * Logs NUNCA contêm a URL completa (só scheme+host redigido).
 */
class LinkInterceptorActivity : android.app.Activity() {

    companion object {
        private const val TAG = "LinkInterceptor"
        const val EXTRA_RESULT = "extra_analysis_result"
        const val EXTRA_SOURCE = "extra_source" // "link" | "qr"
        private const val MAX_URL_LENGTH = 4096
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SecureLinkEngine.ensureInitialized(applicationContext)

        val data = intent?.data
        if (intent?.action == Intent.ACTION_VIEW && data != null) {
            handleLink(data.toString())
        } else {
            // Sem URL, abre a home do app
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            overridePendingTransition(0, 0)
        }
    }

    private fun handleLink(rawUrl: String) {
        val scheme = try { Uri.parse(rawUrl).scheme?.lowercase() } catch (_: Exception) { null }

        // Defesa em profundidade: o manifest só declara http/https, mas validamos de novo aqui.
        // Esquemas perigosos (javascript:, file:, data:, intent:, content:) NUNCA são abertos.
        if (scheme != "http" && scheme != "https") {
            Log.w(TAG, "Esquema recusado: ${scheme ?: "<null>"} (host redigido)")
            finish()
            overridePendingTransition(0, 0)
            return
        }
        if (rawUrl.length > MAX_URL_LENGTH) {
            Log.w(TAG, "URL excede ${MAX_URL_LENGTH} caracteres — recusada")
            finish()
            overridePendingTransition(0, 0)
            return
        }

        val url = rawUrl
        Log.d(TAG, "Link interceptado: ${Redact.url(url)}")
        val result = SecureLinkEngine.analyze(url)
        BrowserHelper.recordLinkCheck(
            applicationContext,
            result.verdict == Verdict.SUSPICIOUS || result.verdict == Verdict.BLOCKED
        )

        if (result.verdict == Verdict.SAFE) {
            // Link legítimo: abre direto no navegador real, sem mostrar nada
            Log.d(TAG, "Link seguro (${Redact.url(url)}, score=${result.riskScore}) -> abrindo no navegador do usuário")
            BrowserHelper.openInTargetBrowser(applicationContext, url)
            finish()
            overridePendingTransition(0, 0)
        } else {
            // Link suspeito/bloqueado: mostra pop-up de alerta
            Log.d(TAG, "Link suspeito (${Redact.url(url)}, score=${result.riskScore}) -> abrindo alerta")
            val intent = Intent(this, VerdictActivity::class.java).apply {
                putExtra(EXTRA_RESULT, toSerializable(result))
                putExtra("extra_original_url", url)
                putExtra(EXTRA_SOURCE, "link")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            finish()
            overridePendingTransition(0, 0)
        }
    }

    private fun toSerializable(r: com.securelink.core.AnalysisResult): SerializableAnalysisResult {
        return SerializableAnalysisResult(
            originalUrl = r.originalUrl,
            finalUrl = r.finalUrl,
            riskScore = r.riskScore,
            verdict = r.verdict.name,
            reasons = r.reasons.map { "${it.code}|${it.severity.name}|${it.messagePt}" },
            impersonatedBrand = r.impersonatedBrand,
            officialDomain = r.officialDomain,
            hasHomograph = r.hasHomograph
        )
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        val data = intent?.data
        if (intent?.action == Intent.ACTION_VIEW && data != null) {
            handleLink(data.toString())
        } else {
            finish()
            overridePendingTransition(0, 0)
        }
    }
}
