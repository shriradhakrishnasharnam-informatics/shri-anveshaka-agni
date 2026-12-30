/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data

/**
 * Enforces Shriradhakrishna Anveshaka Agni's strict OFF-by-default Developer Settings gate.
 * Every developer-only surface (internal URLs, on-device DevTools menu item, remote debugging)
 * stays locked unless explicitly enabled under Settings -> Advanced -> Developer Settings.
 */
object DeveloperGate {

    const val INTERNAL_SCHEME = "agni://"

    private val GATED_ABOUT_PAGES = setOf(
        "about:version",
        "about:flags",
        "about:config",
        "about:support",
        "about:networking",
        "about:memory"
    )

    fun isHomeUrl(url: String): Boolean {
        val norm = url.trim().lowercase()
        return norm == BrowserTabState.ABOUT_HOME || norm == "about:shri-home"
    }

    fun isInternalUrl(url: String): Boolean {
        val norm = url.trim().lowercase().substringBefore('#').substringBefore('?')
        if (norm.startsWith(INTERNAL_SCHEME)) return true
        if (norm in GATED_ABOUT_PAGES) return true
        return false
    }

    fun canonicalInternalRoute(url: String): String {
        val norm = url.trim().lowercase().substringBefore('#').substringBefore('?')
        return when {
            norm == "agni://version" || norm == "about:version" -> "version"
            norm == "agni://flags" || norm == "about:flags" -> "flags"
            norm == "agni://config" || norm == "about:config" -> "config"
            norm == "agni://support" || norm == "about:support" -> "support"
            norm == "agni://networking" || norm == "about:networking" -> "networking"
            norm == "agni://memory" || norm == "about:memory" -> "memory"
            norm.startsWith(INTERNAL_SCHEME) -> norm.removePrefix(INTERNAL_SCHEME).trim('/').ifBlank { "version" }
            else -> norm.removePrefix("about:")
        }
    }

    fun canAccessInternalUrl(settings: BrowserSettings, url: String): Boolean {
        if (isHomeUrl(url)) return true
        if (!isInternalUrl(url)) return true
        return settings.developerModeEnabled && settings.allowInternalUrls
    }

    fun canShowDevToolsMenu(settings: BrowserSettings): Boolean =
        settings.developerModeEnabled && settings.devtoolsMenuEnabled

    fun canEnableRemoteDebugging(settings: BrowserSettings): Boolean =
        settings.developerModeEnabled && settings.remoteDebuggingEnabled

    fun canInstallLocalXpi(settings: BrowserSettings): Boolean =
        settings.developerModeEnabled && settings.allowLocalXpiInstall

    data class FeatureFlagSpec(
        val key: String,
        val title: String,
        val description: String,
        val defaultValue: Boolean
    )

    val DEFAULT_FLAGS: List<FeatureFlagSpec> = listOf(
        FeatureFlagSpec(
            key = "amo_desktop_spoof",
            title = "AMO Desktop Compatibility",
            description = "Present desktop Linux UA on addons.mozilla.org to surface static themes.",
            defaultValue = true
        ),
        FeatureFlagSpec(
            key = "strict_csp_console_fallback",
            title = "Strict-CSP Console Fallback",
            description = "Allow Shriradhakrishna DevTools Runtime.evaluate via content bridge when CSP blocks injection.",
            defaultValue = true
        ),
        FeatureFlagSpec(
            key = "reader_auto_devanagari",
            title = "Reader Devanagari Font Tuning",
            description = "Prefer generous line heights and serif rendering for Hindi & Sanskrit articles.",
            defaultValue = true
        ),
        FeatureFlagSpec(
            key = "verbose_nav_diagnostics",
            title = "Verbose Navigation Diagnostics",
            description = "Record navigation state-machine transitions in offline logs for debugging.",
            defaultValue = false
        ),
        FeatureFlagSpec(
            key = "experimental_tab_memory_saver",
            title = "Tab Memory Saver (Experimental)",
            description = "Keep inactive tabs lightweight on low-memory pressure.",
            defaultValue = false
        )
    )
}
