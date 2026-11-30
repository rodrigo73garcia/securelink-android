package com.securelink.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.securelink.BuildConfig
import com.securelink.R
import com.securelink.core.BrowserHelper

/**
 * Tela de alerta (pop-up) exibida SOMENTE quando o link é suspeito ou bloqueado
 * (veio de link clicado ou de QR code). Design Tokens v1: ícone semântico em
 * círculo, destino em caixa mono, CTA seguro em destaque, detalhes expansíveis.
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
        val blocked = result.verdict == "BLOCKED"
        val suspicious = result.verdict == "SUSPICIOUS"

        val color = when {
            blocked -> R.color.verdict_blocked
            suspicious -> R.color.verdict_suspicious
            else -> R.color.verdict_safe
        }
        val container = when {
            blocked -> R.color.verdict_blocked_container
            suspicious -> R.color.verdict_suspicious_container
            else -> R.color.verdict_safe_container
        }
        val icon = when {
            blocked -> R.drawable.ic_shield_block
            suspicious -> R.drawable.ic_shield_alert
            else -> R.drawable.ic_shield_check
        }
        val label = when {
            blocked -> getString(R.string.verdict_blocked)
            suspicious -> getString(R.string.verdict_suspicious)
            else -> getString(R.string.verdict_safe)
        }

        val mainColor = ContextCompat.getColor(this, color)
        val containerColor = ContextCompat.getColor(this, container)

        val ivIcon = findViewById<ImageView>(R.id.ivVerdictIcon)
        val iconCircle = findViewById<FrameLayout>(R.id.verdictIconCircle)
        val tvVerdict = findViewById<TextView>(R.id.tvVerdictLabel)
        val tvUrl = findViewById<TextView>(R.id.tvUrl)
        val tvScore = findViewById<TextView>(R.id.tvRiskScore)
        val tvReasons = findViewById<TextView>(R.id.tvReasons)
        val tvDetails = findViewById<TextView>(R.id.tvVerdictDetails)
        val btnToggleDetails = findViewById<MaterialButton>(R.id.btnToggleDetails)
        val btnOfficial = findViewById<MaterialButton>(R.id.btnOpenOfficial)
        val btnOpenAnyway = findViewById<MaterialButton>(R.id.btnOpenAnyway)
        val btnCancel = findViewById<MaterialButton>(R.id.btnCancel)
        val banner = findViewById<View>(R.id.brandWarningBanner)
        val tvBrandWarning = findViewById<TextView>(R.id.tvBrandWarning)
        val tvSource = findViewById<TextView>(R.id.tvSource)

        iconCircle.backgroundTintList = ColorStateList.valueOf(containerColor)
        ivIcon.setImageResource(icon)
        ivIcon.imageTintList = ColorStateList.valueOf(mainColor)
        ivIcon.contentDescription = label
        tvVerdict.text = label
        tvVerdict.setTextColor(mainColor)
        tvSource.text = if (source == "qr") getString(R.string.verdict_source_qr) else getString(R.string.verdict_source_link)
        tvUrl.text = originalUrl
        tvScore.text = getString(R.string.verdict_risk, result.riskScore)

        val reasonsText = if (result.reasons.isEmpty()) {
            getString(R.string.verdict_no_reasons)
        } else {
            result.reasons.joinToString("\n") { line ->
                val parts = line.split("|", limit = 3)
                val msg = if (parts.size >= 3) parts[2] else line
                "• $msg"
            }
        }
        tvReasons.text = reasonsText

        // Detalhes técnicos (modo Expert leve): códigos de evidência + versões
        val codes = result.reasons.joinToString("\n") { line ->
            val parts = line.split("|", limit = 3)
            if (parts.size >= 3) "${parts[0]}  [${parts[1]}]" else line
        }
        tvDetails.text = buildString {
            if (codes.isNotBlank()) append(codes).append("\n\n")
            append(getString(R.string.verdict_engine_fmt, "KotlinUrlAnalyzer v1 (offline)", BuildConfig.VERSION_NAME))
        }
        btnToggleDetails.setOnClickListener {
            val show = tvDetails.visibility != View.VISIBLE
            tvDetails.visibility = if (show) View.VISIBLE else View.GONE
            btnToggleDetails.setText(if (show) R.string.verdict_details_hide else R.string.verdict_details_show)
        }

        // Site oficial (se detectou marca personificada): CTA principal
        val officialDomain = result.officialDomain
        val hasOfficial = result.impersonatedBrand != null && !officialDomain.isNullOrBlank()
        if (hasOfficial) {
            banner.visibility = View.VISIBLE
            tvBrandWarning.text = getString(R.string.verdict_brand_warning_fmt, result.impersonatedBrand)
            btnOfficial.visibility = View.VISIBLE
            btnOfficial.text = getString(R.string.verdict_open_official_fmt, officialDomain)
            btnOfficial.setOnClickListener {
                BrowserHelper.openInTargetBrowser(applicationContext, "https://$officialDomain")
                finish()
            }
            // sem CTA oficial: "Cancelar" vira o botão principal (filled); com CTA oficial ele vira secundário
            demoteToOutlined(btnCancel)
        } else {
            banner.visibility = View.GONE
        }

        btnOpenAnyway.text = getString(R.string.verdict_open_anyway)
        btnOpenAnyway.setOnClickListener {
            BrowserHelper.openInTargetBrowser(applicationContext, originalUrl)
            finish()
        }

        btnCancel.text = getString(R.string.verdict_cancel)
        btnCancel.setOnClickListener { finish() }
    }

    /** Rebaixa um botão filled para estilo outlined (contorno + fundo transparente). */
    private fun demoteToOutlined(btn: MaterialButton) {
        val primary = ContextCompat.getColor(this, R.color.primary)
        btn.backgroundTintList = ColorStateList.valueOf(Color.TRANSPARENT)
        btn.setTextColor(primary)
        btn.strokeColor = ColorStateList.valueOf(primary)
        btn.strokeWidth = (2 * resources.displayMetrics.density).toInt()
    }
}
