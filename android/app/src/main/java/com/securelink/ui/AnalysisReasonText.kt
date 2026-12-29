package com.securelink.ui

import android.content.Context
import com.securelink.R

/** Render stable engine codes in the current Android locale, never raw engine messages. */
internal object AnalysisReasonText {
    fun get(context: Context, code: String, brand: String? = null): String {
        if (code == "typosquatting" && !brand.isNullOrBlank()) {
            return context.getString(R.string.reason_brand_mismatch, brand)
        }
        val label = when (code) {
            "invalid_url" -> R.string.reason_invalid_url
            "homograph" -> R.string.reason_homograph
            "unicode_control" -> R.string.reason_unicode_control
            "unicode_tag" -> R.string.reason_unicode_tag
            "unicode_selector" -> R.string.reason_unicode_selector
            "blocklist" -> R.string.reason_blocklist
            "official_domain" -> R.string.reason_official_domain
            "typosquatting" -> R.string.reason_typosquatting
            "suspicious_tld" -> R.string.reason_suspicious_tld
            "ip_host" -> R.string.reason_ip_host
            "ipv6_host" -> R.string.reason_ipv6_host
            "at_symbol" -> R.string.reason_at_symbol
            "phishing_keywords" -> R.string.reason_phishing_keywords
            "many_subdomains" -> R.string.reason_many_subdomains
            "long_url" -> R.string.reason_long_url
            "non_standard_port" -> R.string.reason_non_standard_port
            "cleartext_http" -> R.string.reason_cleartext_http
            "many_hyphens" -> R.string.reason_many_hyphens
            "phishing_keywords_in_path" -> R.string.reason_phishing_keywords_in_path
            "url_shortener" -> R.string.reason_url_shortener
            "parse_error" -> R.string.reason_parse_error
            "ok" -> R.string.reason_ok
            else -> R.string.reason_unavailable
        }
        return context.getString(label)
    }
}
