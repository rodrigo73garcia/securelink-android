package com.securelink.ui

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.zxing.integration.android.IntentIntegrator
import com.securelink.R
import com.securelink.core.BrowserHelper
import com.securelink.core.DomainSuggestion
import com.securelink.core.NotificationHelper
import com.securelink.core.QrDecoder
import com.securelink.core.QrPayloadParser
import com.securelink.core.RedirectResolver
import com.securelink.core.SecureLinkEngine
import com.securelink.core.Verdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Tela inicial do app (aberta pelo ícone, pela notificação de alerta ou por share).
 *
 * Recursos:
 *  - Ativar/reativar o SecureLink como navegador padrão (1 toque, RoleManager)
 *  - Escolher o navegador de destino dos links (salvo só internamente)
 *  - Testador manual de link, com opção de seguir redirecionamentos (opt-in, SSRF-safe)
 *  - QR Shield: escanear QR pela câmera ou escolher imagem da galeria/compartilhamento
 *  - Recebe ACTION_SEND de texto (link em texto) e de imagens (QR em imagem compartilhada)
 */
class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_REPROMPT = "extra_reprompt"
    }

    private val requestDefaultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { _ ->
            refreshStatus()
        }

    private val requestNotifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) decodeQrFromUri(uri)
        }

    private var manualCheck: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SecureLinkEngine.ensureInitialized(this)
        NotificationHelper.ensureChannels(this)
        setContentView(R.layout.activity_main)

        requestNotificationPermissionIfNeeded()

        // Na primeira vez, detecta o navegador padrão ANTES de pedir pra virar padrão
        val firstRun = !BrowserHelper.hasPromptedOnce(this)
        if (firstRun) {
            BrowserHelper.detectAndSavePreviousDefaultBrowser(this)
        }

        findViewById<Button>(R.id.btnSetDefault).setOnClickListener {
            promptSetAsDefault()
        }

        findViewById<Button>(R.id.btnChangeBrowser).setOnClickListener {
            showBrowserPicker()
        }

        findViewById<Button>(R.id.btnTestLink).setOnClickListener {
            val input = findViewById<EditText>(R.id.etTestUrl).text.toString().trim()
            if (input.isNotEmpty()) {
                testLink(input, findViewById<CheckBox>(R.id.cbRedirects).isChecked)
            }
        }

        findViewById<EditText>(R.id.etTestUrl).doAfterTextChanged { resetManualCheck() }
        findViewById<CheckBox>(R.id.cbRedirects).setOnCheckedChangeListener { _, _ -> resetManualCheck() }

        findViewById<Button>(R.id.btnScanQr).setOnClickListener {
            startQrScanner()
        }

        findViewById<Button>(R.id.btnQrGallery).setOnClickListener {
            pickImage.launch("image/*")
        }

        refreshStatus()

        if (firstRun) {
            // Onboarding curto e didático (3 passos); não empilha com o diálogo de reativação
            showOnboarding()
        } else {
            // Veio da notificação de alerta?
            val fromNotification = intent?.getBooleanExtra(EXTRA_REPROMPT, false) == true
            maybeShowRepromptDialog(fromNotification)
        }

        // Veio por share (texto ou imagem)?
        handleIncomingShare(intent)
    }

    private fun showOnboarding() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.onboarding_title))
            .setMessage(getString(R.string.onboarding_msg))
            .setPositiveButton(getString(R.string.onboarding_cta)) { d, _ ->
                d.dismiss()
                promptSetAsDefault()
            }
            .setNegativeButton(getString(R.string.onboarding_later)) { d, _ ->
                d.dismiss()
                BrowserHelper.markPromptedOnce(this)
            }
            .setCancelable(false)
            .show()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        if (BrowserHelper.shouldShowRepromptDialog(this)) {
            maybeShowRepromptDialog(false)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_REPROMPT, false)) {
            maybeShowRepromptDialog(true)
        }
        handleIncomingShare(intent)
    }

    // ------------------------------------------------------------------
    // Share recebido (ACTION_SEND)
    // ------------------------------------------------------------------
    private fun handleIncomingShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val type = intent.type ?: return
        when {
            type.startsWith("text/") -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
                findViewById<EditText>(R.id.etTestUrl).setText(text.trim())
            }
            type.startsWith("image/") -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (uri != null) decodeQrFromUri(uri)
            }
        }
    }

    // ------------------------------------------------------------------
    // QR Shield
    // ------------------------------------------------------------------
    private fun startQrScanner() {
        val integrator = IntentIntegrator(this)
        integrator.setPrompt(getString(R.string.qr_prompt))
        integrator.setBeepEnabled(true)
        integrator.setOrientationLocked(false)
        integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
        integrator.initiateScan()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val scanResult = IntentIntegrator.parseActivityResult(requestCode, resultCode, data)
        if (scanResult != null && !scanResult.contents.isNullOrBlank()) {
            handleQrContent(scanResult.contents)
            return
        }
        super.onActivityResult(requestCode, resultCode, data)
    }

    private fun decodeQrFromUri(uri: Uri) {
        resetManualCheck()
        lifecycleScope.launch {
            val tv = findViewById<TextView>(R.id.tvTestResult)
            tv.text = getString(R.string.test_analyzing)
            val codes = withContext(Dispatchers.Default) { QrDecoder.decodeUri(applicationContext, uri) }
            if (codes.isEmpty()) {
                tv.text = getString(R.string.qr_none_found)
            } else {
                if (codes.size > 1) {
                    tv.text = getString(R.string.qr_multiple, codes.size)
                }
                handleQrContent(codes.first())
            }
        }
    }

    /** Analisa o conteúdo do QR. NUNCA abre nada automaticamente: URL segura exige confirmação. */
    private fun handleQrContent(raw: String) {
        val payload = QrPayloadParser.parse(raw)
        when (payload.type) {
            com.securelink.core.QrPayload.Type.URL -> handleQrUrl(payload)
            else -> showQrInfoDialog(payload)
        }
    }

    private fun handleQrUrl(payload: com.securelink.core.QrPayload) {
        val url = payload.url ?: return
        lifecycleScope.launch {
            val result = withContext(Dispatchers.Default) { SecureLinkEngine.analyze(url) }
            if (result.verdict == Verdict.SAFE) {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(getString(R.string.qr_result_title))
                    .setMessage(getString(R.string.qr_safe_open_q) + "\n\n" + url)
                    .setPositiveButton(getString(R.string.qr_open_browser)) { d, _ ->
                        d.dismiss()
                        BrowserHelper.openInTargetBrowser(applicationContext, url)
                    }
                    .setNegativeButton(getString(R.string.qr_close), null)
                    .show()
            } else {
                val intent = Intent(this@MainActivity, VerdictActivity::class.java).apply {
                    putExtra(LinkInterceptorActivity.EXTRA_RESULT, toSerializable(result))
                    putExtra("extra_original_url", url)
                    putExtra(LinkInterceptorActivity.EXTRA_SOURCE, "qr")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            }
        }
    }

    private fun showQrInfoDialog(payload: com.securelink.core.QrPayload) {
        val sb = StringBuilder()
        sb.append(payload.title).append("\n\n")
        payload.details.forEach { (k, v) -> sb.append("$k: $v\n") }
        if (!payload.warning.isNullOrBlank()) sb.append("\n").append(getString(R.string.qr_warning)).append(payload.warning)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.qr_result_title))
            .setMessage(sb.toString())
            .setPositiveButton(getString(R.string.dialog_ok), null)
            .show()
    }

    private fun toSerializable(r: com.securelink.core.AnalysisResult): SerializableAnalysisResult {
        return SerializableAnalysisResult(
            originalUrl = r.originalUrl,
            finalUrl = r.finalUrl,
            riskScore = r.riskScore,
            verdict = r.verdict.name,
            reasons = r.reasons.map { "${it.code}|${it.severity.name}" },
            impersonatedBrand = r.impersonatedBrand,
            officialDomain = r.officialDomain,
            hasHomograph = r.hasHomograph
        )
    }

    // ------------------------------------------------------------------
    // Permissões / status / diálogos (iguais ao fluxo anterior, com i18n)
    // ------------------------------------------------------------------
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun maybeShowRepromptDialog(fromNotification: Boolean) {
        val isDefault = BrowserHelper.isSecureLinkDefaultBrowser(this)
        val usedBefore = BrowserHelper.hasPromptedOnce(this)
        val declinedRecently = BrowserHelper.hasDeclinedRecently(this, 7L * 24 * 60 * 60 * 1000)

        if (isDefault || !usedBefore || declinedRecently) return
        if (!fromNotification && !BrowserHelper.shouldShowRepromptDialog(this)) return

        BrowserHelper.markRepromptShown(this)
        NotificationHelper.cancelNotDefaultNotification(this)

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.dialog_continue_title))
            .setMessage(getString(R.string.dialog_continue_msg))
            .setPositiveButton(getString(R.string.dialog_yes)) { dialog, _ ->
                dialog.dismiss()
                BrowserHelper.clearDeclined(this)
                showBrowserPicker(afterPick = { promptSetAsDefault() })
            }
            .setNegativeButton(getString(R.string.dialog_not_now)) { dialog, _ ->
                dialog.dismiss()
                BrowserHelper.markDeclined(this)
                refreshStatus()
            }
            .setCancelable(true)
            .show()
    }

    private fun refreshStatus() {
        val isDefault = BrowserHelper.isSecureLinkDefaultBrowser(this)
        val tvStatusTitle = findViewById<TextView>(R.id.tvStatusTitle)
        val tvStatusDesc = findViewById<TextView>(R.id.tvStatusDesc)
        val ivStatusIcon = findViewById<ImageView>(R.id.ivStatusIcon)
        val btnSetDefault = findViewById<Button>(R.id.btnSetDefault)
        val (checked, blocked) = BrowserHelper.getStats(this)

        if (isDefault) {
            NotificationHelper.cancelNotDefaultNotification(this)
            tvStatusTitle.text = getString(R.string.status_active_title)
            tvStatusDesc.text = getString(R.string.status_active_desc)
            ivStatusIcon.setImageResource(R.drawable.ic_shield_check)
            ivStatusIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.success))
            btnSetDefault.text = getString(R.string.btn_already_default)
            btnSetDefault.isEnabled = false
        } else {
            tvStatusTitle.text = getString(R.string.status_inactive_title)
            tvStatusDesc.text = getString(R.string.status_inactive_desc)
            ivStatusIcon.setImageResource(R.drawable.ic_shield_alert)
            ivStatusIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.warning))
            btnSetDefault.text = getString(R.string.btn_reactivate)
            btnSetDefault.isEnabled = true
        }

        val target = BrowserHelper.getSavedTargetBrowser(this)
        findViewById<TextView>(R.id.tvTargetBrowser).text =
            if (target != null) getString(R.string.target_browser_fmt, target.label)
            else getString(R.string.target_none)

        findViewById<TextView>(R.id.tvStats).text = getString(R.string.stats_fmt, checked, blocked)
    }

    private fun promptSetAsDefault() {
        BrowserHelper.detectAndSavePreviousDefaultBrowser(this)
        BrowserHelper.markPromptedOnce(this)
        try {
            requestDefaultLauncher.launch(BrowserHelper.createRequestDefaultBrowserIntent(this))
        } catch (_: Exception) {
            try {
                startActivity(BrowserHelper.createRequestDefaultBrowserIntent(this))
            } catch (_: Exception) {
            }
        }
    }

    private fun showBrowserPicker(afterPick: (() -> Unit)? = null) {
        val browsers = BrowserHelper.getInstalledBrowsers(this)
        if (browsers.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_no_browser_title))
                .setMessage(getString(R.string.dialog_no_browser_msg))
                .setPositiveButton(getString(R.string.dialog_ok), null)
                .show()
            return
        }

        val names = browsers.map { it.label }.toTypedArray()
        val current = BrowserHelper.getSavedTargetBrowser(this)
        val checkedItem = browsers.indexOfFirst { it.packageName == current?.packageName }

        // The standard message panel replaces the list in an AlertDialog.
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.dialog_pick_browser_title))
            .setSingleChoiceItems(names, checkedItem) { dialog, which ->
                BrowserHelper.saveTargetBrowser(
                    this,
                    browsers[which].packageName,
                    browsers[which].label
                )
                refreshStatus()
                dialog.dismiss()
                afterPick?.invoke()
            }
            .setNegativeButton(getString(R.string.dialog_cancel), null)
            .show()
    }

    // ------------------------------------------------------------------
    // Testador manual (+ redirect shield opt-in)
    // ------------------------------------------------------------------
    private fun testLink(url: String, followRedirects: Boolean) {
        resetManualCheck()
        val tvResult = findViewById<TextView>(R.id.tvTestResult)
        tvResult.setTextColor(ContextCompat.getColor(this, R.color.on_surface))
        tvResult.text = getString(R.string.test_analyzing)
        manualCheck = lifecycleScope.launch {
            val result = withContext(Dispatchers.Default) { SecureLinkEngine.analyze(url) }
            val (label, colorRes) = when (result.verdict) {
                Verdict.SAFE -> getString(R.string.test_safe, result.riskScore) to R.color.success
                Verdict.SUSPICIOUS -> getString(R.string.test_suspicious, result.riskScore) to R.color.warning
                Verdict.BLOCKED -> getString(R.string.test_blocked, result.riskScore) to R.color.danger
            }
            val reasons = result.reasons.joinToString("\n") {
                "• ${AnalysisReasonText.get(this@MainActivity, it.code, result.impersonatedBrand)}"
            }
            var text = "$label\n\n$reasons"

            if (followRedirects) {
                text += "\n\n${getString(R.string.test_redirect_header)}\n"
                val hops = withContext(Dispatchers.IO) { RedirectResolver.resolve(url) }
                hops.forEachIndexed { i, hop ->
                    val st = if (hop.status >= 0) "HTTP ${hop.status}" else "—"
                    val note = hop.note?.let { "  ($it)" } ?: ""
                    text += "${i + 1}. [$st] score=${hop.riskScore} ${hop.verdict} ${hop.url.take(90)}$note\n"
                }
            }
            tvResult.text = text
            tvResult.setTextColor(ContextCompat.getColor(this@MainActivity, colorRes))
            if (!followRedirects && result.verdict == Verdict.SAFE &&
                result.reasons.singleOrNull()?.code == "ok") {
                DomainSuggestion.host(BrowserHelper.normalizeUrl(url))?.let(::offerDomainSuggestion)
            }
        }
    }

    private fun resetManualCheck() {
        manualCheck?.cancel()
        findViewById<Button>(R.id.btnSuggestDomain).apply {
            visibility = View.GONE
            setOnClickListener(null)
        }
    }

    private fun offerDomainSuggestion(host: String) {
        findViewById<Button>(R.id.btnSuggestDomain).apply {
            visibility = View.VISIBLE
            setOnClickListener {
                androidx.appcompat.app.AlertDialog.Builder(this@MainActivity)
                    .setTitle(R.string.suggest_domain)
                    .setMessage(getString(R.string.suggest_domain_preview, host))
                    .setPositiveButton(R.string.suggest_domain_share) { _, _ ->
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, host)
                        }
                        startActivity(Intent.createChooser(share, getString(R.string.suggest_domain_share)))
                    }
                    .setNegativeButton(R.string.dialog_cancel, null)
                    .show()
            }
        }
    }
}
