package com.securelink.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.securelink.R
import com.securelink.core.BrowserHelper

/**
 * Tela de alerta (pop-up) exibida SOMENTE quando o link é suspeito ou bloqueado
 * (veio de link clicado ou de QR code).
 * Opções: abrir site oficial, abrir mesmo assim no navegador real, ou cancelar.
 */
class VerdictActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verdict)

        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(LinkInterceptorActivity.EXTRA_RESULT, SerializableAnalysisResult::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra(LinkInterceptorActivity.EXTRA_RESULT) as? SerializableAnalysisResult
        }
        val originalUrl = intent.getStringExtra("extra_original_url")
            ?: result?.originalUrl
            ?: ""
        val source = intent.getStringExtra(LinkInterceptorActivity.EXTRA_SOURCE) ?: "link"

        if (result == null) {
            finish()
            return
        }

        setupUI(result, originalUrl, source)
    }

    private fun setupUI(result: SerializableAnalysisResult, originalUrl: String, source: String) {
        val color = when (result.verdict) {
            "BLOCKED" -> 0xFFC62828.toInt()
            "SUSPICIOUS" -> 0xFFF9A825.toInt()
            else -> 0xFF2E7D32.toInt()
        }
        val emoji = when (result.verdict) {
            "BLOCKED" -> "🚫"
            "SUSPICIOUS" -> "⚠️"
            else -> "✅"
        }
        val label = when (result.verdict) {
            "BLOCKED" -> getString(R.string.verdict_blocked)
            "SUSPICIOUS" -> getString(R.string.verdict_suspicious)
            else -> getString(R.string.verdict_safe)
        }

        val cardHeader = findViewById<View>(R.id.verdictHeader)
        val tvVerdict = findViewById<TextView>(R.id.tvVerdictLabel)
        val tvUrl = findViewById<TextView>(R.id.tvUrl)
        val tvScore = findViewById<TextView>(R.id.tvRiskScore)
        val tvReasons = findViewById<TextView>(R.id.tvReasons)
        val btnOfficial = findViewById<Button>(R.id.btnOpenOfficial)
        val btnOpenAnyway = findViewById<Button>(R.id.btnOpenAnyway)
        val btnCancel = findViewById<Button>(R.id.btnCancel)
        val tvBrandWarning = findViewById<TextView>(R.id.tvBrandWarning)
        val tvSource = findViewById<TextView>(R.id.tvSource)

        cardHeader.setBackgroundColor(color)
        tvVerdict.text = "$emoji $label"
        tvSource.text = if (source == "qr") getString(R.string.verdict_source_qr) else getString(R.string.verdict_source_link)
        tvUrl.text = originalUrl
        tvScore.text = getString(R.string.verdict_risk, result.riskScore)

        val reasonsText = result.reasons.joinToString("\n") { line ->
            val parts = line.split("|", limit = 3)
            val msg = if (parts.size >= 3) parts[2] else line
            "• $msg"
        }
        tvReasons.text = reasonsText

        // Site oficial (se detectou marca personificada)
        val officialDomain = result.officialDomain
        if (result.impersonatedBrand != null && !officialDomain.isNullOrBlank()) {
            tvBrandWarning.visibility = View.VISIBLE
            tvBrandWarning.text = getString(R.string.verdict_brand_warning_fmt, result.impersonatedBrand)
            btnOfficial.visibility = View.VISIBLE
            btnOfficial.text = getString(R.string.verdict_open_official_fmt, officialDomain)
            btnOfficial.setOnClickListener {
                BrowserHelper.openInTargetBrowser(applicationContext, "https://$officialDomain")
                finish()
            }
        } else {
            btnOfficial.visibility = View.GONE
            tvBrandWarning.visibility = View.GONE
        }

        btnOpenAnyway.text = getString(R.string.verdict_open_anyway)
        btnOpenAnyway.setOnClickListener {
            BrowserHelper.openInTargetBrowser(applicationContext, originalUrl)
            finish()
        }

        btnCancel.text = getString(R.string.verdict_cancel)
        btnCancel.setOnClickListener {
            finish()
        }
    }
}
