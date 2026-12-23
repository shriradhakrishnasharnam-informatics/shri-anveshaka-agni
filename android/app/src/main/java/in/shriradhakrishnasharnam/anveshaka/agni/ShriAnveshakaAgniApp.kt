/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni

import android.app.Application
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.BrowserStore
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.TrackingProtectionLevel
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

class ShriAnveshakaAgniApp : Application() {

    lateinit var store: BrowserStore
        private set

    lateinit var geckoRuntime: GeckoRuntime
        private set

    override fun onCreate() {
        super.onCreate()
        store = BrowserStore(this)
        val settings = store.settings.value

        val contentBlocking = when (settings.trackingProtection) {
            TrackingProtectionLevel.STRICT -> ContentBlocking.Settings.Builder()
                .antiTracking(ContentBlocking.AntiTracking.STRICT)
                .safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT)
                .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
                .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.STRICT)
                .build()
            TrackingProtectionLevel.STANDARD -> ContentBlocking.Settings.Builder()
                .antiTracking(ContentBlocking.AntiTracking.DEFAULT)
                .safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT)
                .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS)
                .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.DEFAULT)
                .build()
            TrackingProtectionLevel.OFF -> ContentBlocking.Settings.Builder()
                .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.NONE)
                .build()
        }

        val runtimeSettings = GeckoRuntimeSettings.Builder()
            .contentBlocking(contentBlocking)
            .javaScriptEnabled(true)
            .globalPrivacyControlEnabled(true)
            .extensionsWebAPIEnabled(true)
            .consoleOutput(true)
            .automaticFontSizeAdjustment(true)
            .remoteDebuggingEnabled(settings.remoteDebuggingEnabled)
            .trustedRecursiveResolverMode(settings.dohMode.trrMode)
            .trustedRecursiveResolverUri(settings.dohUri)
            .allowInsecureConnections(
                if (settings.httpsOnly) GeckoRuntimeSettings.HTTPS_ONLY
                else GeckoRuntimeSettings.ALLOW_ALL
            )
            .build()

        geckoRuntime = GeckoRuntime.create(this, runtimeSettings)
    }

    fun applyPrivacySettings() {
        val s = store.settings.value
        val rt = geckoRuntime.settings
        rt.setRemoteDebuggingEnabled(s.remoteDebuggingEnabled)
        rt.setTrustedRecursiveResolverMode(s.dohMode.trrMode)
        rt.setTrustedRecursiveResolverUri(s.dohUri)
        rt.setAllowInsecureConnections(
            if (s.httpsOnly) GeckoRuntimeSettings.HTTPS_ONLY
            else GeckoRuntimeSettings.ALLOW_ALL
        )
        val cb = rt.contentBlocking
        when (s.trackingProtection) {
            TrackingProtectionLevel.STRICT -> {
                cb.setEnhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.STRICT)
                cb.setCookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
            }
            TrackingProtectionLevel.STANDARD -> {
                cb.setEnhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.DEFAULT)
                cb.setCookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS)
            }
            TrackingProtectionLevel.OFF -> {
                cb.setEnhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.NONE)
            }
        }
    }
}
