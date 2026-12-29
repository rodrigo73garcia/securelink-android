package com.securelink.ui

import android.Manifest
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.securelink.alerts.AlertSettings
import com.securelink.alerts.MessageTriage
import android.app.AlertDialog
import android.content.Intent
import android.content.ClipboardManager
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
import com.securelink.core.UnicodeSafetyDetector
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
            if (BrowserHelper.isSecureLinkDefaultBrowser(this)) {
                BrowserHelper.markPromptedOnce(this)
                requestNotificationPermissionIfNeeded()
            }
        }

    private val requestNotifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    private val allowAlerts = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) configureWatch() else refreshWatch()
    }

    private fun accessGranted() = packageName in NotificationManagerCompat.getEnabledListenerPackages(this)
    private fun canNotify() = NotificationManagerCompat.from(this).areNotificationsEnabled() && AlertSettings.channelAvailable(this)

    private fun openWatchSettings() {
        val action = if ((AlertSettings.enabled(this) && !canNotify()) && Build.VERSION.SDK_INT >= 26)
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        else if (AlertSettings.enabled(this) && !canNotify()) Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        else Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        try {
            startActivity(action)
        } catch (_: RuntimeException) {
            android.widget.Toast.makeText(this, R.string.watch_error, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun configureWatch() {
        if (!canNotify() || !accessGranted()) openWatchSettings()
        refreshWatch()
    }

    private fun refreshWatch() {
        val enabled = AlertSettings.enabled(this)
        val granted = accessGranted()
        val active = enabled && granted && canNotify()
        findViewById<TextView>(R.id.watchStatus).setText(when {
            active -> R.string.watch_on
            enabled -> R.string.watch_pending
            else -> R.string.watch_off
        })
        findViewById<TextView>(R.id.watchHint).setText(when {
            enabled -> R.string.watch_coverage
            granted -> R.string.watch_stopped
            else -> R.string.watch_hint
        })
        findViewById<Button>(R.id.watchManage).apply {
            visibility = if (enabled || granted) View.VISIBLE else View.GONE
            setText(if (enabled && !active) R.string.watch_resume else R.string.watch_manage)
            setOnClickListener { openWatchSettings() }
        }
        findViewById<Button>(R.id.watchButton).apply {
            setText(if (enabled) R.string.watch_pause else R.string.watch_enable)
            setOnClickListener { toggleWatch() }
        }
    }

    private fun toggleWatch() {
        if (AlertSettings.enabled(this)) {
            AlertSettings.setEnabled(this, false)
            refreshWatch()
            return
        }
        AlertDialog.Builder(this).setTitle(R.string.watch_title).setMessage(R.string.watch_notice)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.watch_allow) { _, _ ->
                AlertSettings.setEnabled(this, true)
                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) allowAlerts.launch(Manifest.permission.POST_NOTIFICATIONS)
                else configureWatch()
            }.show()
    }

    private fun checkProvidedText(text: String) {
        val input = findViewById<EditText>(R.id.etTestUrl)
        findViewById<CheckBox>(R.id.cbRedirects).isChecked = false
        input.setText(if (text.length <= 16000) text else "")
        testLink(text, false)
    }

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
            } else {
                findViewById<TextView>(R.id.tvTestResult).text = getString(R.string.verify_empty)
            }
        }

        findViewById<Button>(R.id.btnPaste).setOnClickListener {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            val text = try {
                clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString().orEmpty()
            } catch (_: SecurityException) { "" }
            if (text.isBlank()) {
                resetManualCheck()
                findViewById<TextView>(R.id.tvTestResult).text = getString(R.string.verify_empty)
            } else {
                checkProvidedText(text)
            }
        }
        findViewById<Button>(R.id.careHelp).setOnClickListener { button ->
            val steps = findViewById<TextView>(R.id.careSteps)
            val show = steps.visibility != View.VISIBLE
            steps.visibility = if (show) View.VISIBLE else View.GONE
            (button as Button).setText(if (show) R.string.care_close else R.string.care_help)
            if (show) steps.post { steps.requestRectangleOnScreen(android.graphics.Rect(0, 0, steps.width, steps.lineHeight * 3)) }
        }
        findViewById<Button>(R.id.btnClear).setOnClickListener {
            findViewById<EditText>(R.id.etTestUrl).text.clear()
            findViewById<TextView>(R.id.tvTestResult).text = ""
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

        if (intent?.getBooleanExtra(EXTRA_REPROMPT, false) == true) maybeShowRepromptDialog(true)
        handleIncomingShare(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshWatch()
        refreshStatus()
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
            type == "text/plain" -> {
                val text = runCatching { intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString() }.getOrNull() ?: return
                intent.removeExtra(Intent.EXTRA_TEXT)
                checkProvidedText(text)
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
            BrowserHelper.markPromptedOnce(this)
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

        findViewById<TextView>(R.id.tvStats).text = getString(R.string.stats_fmt, checked, blocked) + "\n" +
            getString(if (com.securelink.core.KotlinUrlAnalyzer.hasLocalList()) R.string.list_cached else R.string.list_missing)
    }

    private fun promptSetAsDefault() {
        BrowserHelper.detectAndSavePreviousDefaultBrowser(this)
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
    private fun testLink(message: String, followRedirects: Boolean) {
        resetManualCheck()
        val tvResult = findViewById<TextView>(R.id.tvTestResult)
        tvResult.setTextColor(ContextCompat.getColor(this, R.color.on_surface))
        tvResult.text = getString(R.string.test_analyzing)
        manualCheck = lifecycleScope.launch {
            if (message.length > 16000) {
                tvResult.text = getString(R.string.too_long)
                return@launch
            }
            val (hidden, links) = withContext(Dispatchers.Default) {
                UnicodeSafetyDetector.inspect(message) to UnicodeSafetyDetector.links(message)
            }
            val advice = withContext(Dispatchers.Default) { MessageTriage.advice(message) }
            val urgent = advice != null
            val warning = when (advice) {
                MessageTriage.Advice.NEW_NUMBER -> getString(R.string.care_number)
                MessageTriage.Advice.SCREEN -> getString(R.string.care_screen)
                MessageTriage.Advice.TRANSFER -> getString(R.string.care_account)
                MessageTriage.Advice.URGENT -> getString(R.string.pressure_notice)
                null -> ""
            }.let { if (it.isEmpty()) it else "$it\n\n" }
            val note = warning + if (hidden.isEmpty()) "" else {
                val codes = hidden.groupingBy { it.codePoint }.eachCount().entries.take(6)
                    .joinToString(", ") { "U+%04X × %d".format(it.key, it.value) }
                getString(R.string.hidden_notice, hidden.size, codes) + "\n\n"
            }
            if (urgent || links.size != 1 || hidden.isNotEmpty() || links.first() != message || message.length > 2048) {
                val lines = links.take(6).mapIndexed { i, link ->
                    val state = if (link.length > 2048) getString(R.string.too_long) else {
                        val check = withContext(Dispatchers.Default) { SecureLinkEngine.analyze(link) }
                        val label = when (check.verdict) {
                            Verdict.SAFE -> R.string.test_safe
                            Verdict.SUSPICIOUS -> R.string.test_suspicious
                            Verdict.BLOCKED -> R.string.test_blocked
                        }
                        getString(label, check.riskScore) + "\n" + check.reasons.joinToString("\n") {
                            AnalysisReasonText.get(this@MainActivity, it.code, check.impersonatedBrand)
                        }
                    }
                    val destination = runCatching {
                        java.net.URI(BrowserHelper.normalizeUrl(link)).host
                    }.getOrNull()?.take(253).orEmpty()
                    "${i+1}. $destination\n$state"
                }
                tvResult.text = note + (if (links.isEmpty()) { if (urgent) "" else getString(R.string.verify_no_link) } else
                    getString(R.string.local_only) + "\n" + lines.joinToString("\n\n")) +
                    if (links.size > 6) "\n" + getString(R.string.partial) else ""
                return@launch
            }
            val url = links.single()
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
                val hops = withContext(Dispatchers.IO) { RedirectResolver.resolve(BrowserHelper.normalizeUrl(url)) }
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
        findViewById<TextView>(R.id.tvTestResult).text = ""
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