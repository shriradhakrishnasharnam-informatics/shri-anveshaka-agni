/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Process
import android.util.Log
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.crash.CrashLogger
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserStore
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.TrackingProtectionLevel
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.themes.FirefoxThemeManager
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

class ShriradhakrishnaAnveshakaAgniApp : Application() {

    lateinit var store: BrowserStore
        private set

    lateinit var themeManager: FirefoxThemeManager
        private set

    @Volatile
    private var runtimeInstance: GeckoRuntime? = null
    private val runtimeLock = Any()

    @Volatile
    var isMainAppProcess: Boolean = true
        private set

    override fun onCreate() {
        super.onCreate()
        isMainAppProcess = checkIsMainProcess()
        // GeckoView spawns child processes (:tab, :gpu, :socket, :crashhelper).
        // Application.onCreate() runs in every process — NEVER create GeckoRuntime in child processes!
        if (!isMainAppProcess) {
            return
        }

        CrashLogger.install(this)
        CrashLogger.lastScreen = "Application"
        CrashLogger.lastAction = "init_store"

        store = runCatching { BrowserStore(this) }
            .getOrElse { err ->
                CrashLogger.recordNonFatal(this, "BrowserStore.init", err)
                BrowserStore(this)
            }

        themeManager = runCatching { FirefoxThemeManager(this) }
            .getOrElse { err ->
                CrashLogger.recordNonFatal(this, "FirefoxThemeManager.init", err)
                FirefoxThemeManager(this)
            }

        // Do NOT create GeckoRuntime eagerly if a crash log exists, so MainActivity can show
        // Crash Recovery / Safe Mode dialog first before initializing extensions/remote debugging.
        if (!CrashLogger.hasCrashLog(this)) {
            CrashLogger.lastAction = "init_geckoruntime"
            runCatching { getOrCreateRuntime(safeMode = false) }
                .onFailure { err -> CrashLogger.recordNonFatal(this, "GeckoRuntime.eagerInit", err) }
        }
    }

    /**
     * Synchronized process-wide GeckoRuntime singleton.
     * Safe against Activity recreation, rotation, theme/language changes, and unsupported flags.
     */
    fun getOrCreateRuntime(safeMode: Boolean = false): GeckoRuntime {
        runtimeInstance?.let { return it }
        synchronized(runtimeLock) {
            runtimeInstance?.let { return it }
            CrashLogger.isSafeModeActive = safeMode
            val settings = if (::store.isInitialized) store.settings.value else null

            val created = runCatching {
                val builder = GeckoRuntimeSettings.Builder()
                runCatching { builder.javaScriptEnabled(true) }
                runCatching { builder.automaticFontSizeAdjustment(true) }
                runCatching { builder.consoleOutput(true) }

                if (!safeMode && settings != null) {
                    val contentBlocking = buildContentBlocking(settings.trackingProtection)
                    if (contentBlocking != null) {
                        runCatching { builder.contentBlocking(contentBlocking) }
                    }
                    runCatching { builder.globalPrivacyControlEnabled(true) }
                    runCatching { builder.extensionsWebAPIEnabled(true) }
                    runCatching { builder.remoteDebuggingEnabled(settings.developerModeEnabled && settings.remoteDebuggingEnabled) }
                    runCatching { builder.trustedRecursiveResolverMode(settings.dohMode.trrMode) }
                    if (settings.dohUri.isNotBlank()) {
                        runCatching { builder.trustedRecursiveResolverUri(settings.dohUri) }
                    }
                    runCatching {
                        builder.allowInsecureConnections(
                            if (settings.httpsOnly) GeckoRuntimeSettings.HTTPS_ONLY
                            else GeckoRuntimeSettings.ALLOW_ALL
                        )
                    }
                } else {
                    // Safe mode keeps JS & Web APIs minimal to guarantee clean startup.
                    runCatching { builder.remoteDebuggingEnabled(false) }
                }

                GeckoRuntime.create(this, builder.build())
            }.recoverCatching { firstErr ->
                Log.w(TAG, "Full GeckoRuntimeSettings failed; retrying minimal defaults", firstErr)
                CrashLogger.recordNonFatal(this, "GeckoRuntime.create.full", firstErr)
                val minimal = GeckoRuntimeSettings.Builder()
                    .javaScriptEnabled(true)
                    .build()
                GeckoRuntime.create(this, minimal)
            }.getOrElse { fatalErr ->
                Log.e(TAG, "GeckoRuntime.create failed; trying GeckoRuntime.getDefault", fatalErr)
                CrashLogger.recordNonFatal(this, "GeckoRuntime.create.minimal", fatalErr)
                GeckoRuntime.getDefault(this)
            }

            runtimeInstance = created
            return created
        }
    }

    fun applyPrivacySettings() {
        val runtime = runtimeInstance ?: return
        val s = if (::store.isInitialized) store.settings.value else return
        val rt = runtime.settings
        runCatching { rt.setRemoteDebuggingEnabled(s.developerModeEnabled && s.remoteDebuggingEnabled && !CrashLogger.isSafeModeActive) }
            .onFailure { CrashLogger.recordNonFatal(this, "applyPrivacy.remoteDebug", it) }
        runCatching { rt.setTrustedRecursiveResolverMode(s.dohMode.trrMode) }
            .onFailure { CrashLogger.recordNonFatal(this, "applyPrivacy.dohMode", it) }
        if (s.dohUri.isNotBlank()) {
            runCatching { rt.setTrustedRecursiveResolverUri(s.dohUri) }
                .onFailure { CrashLogger.recordNonFatal(this, "applyPrivacy.dohUri", it) }
        }
        runCatching {
            rt.setAllowInsecureConnections(
                if (s.httpsOnly) GeckoRuntimeSettings.HTTPS_ONLY
                else GeckoRuntimeSettings.ALLOW_ALL
            )
        }.onFailure { CrashLogger.recordNonFatal(this, "applyPrivacy.httpsOnly", it) }

        runCatching {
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
        }.onFailure { CrashLogger.recordNonFatal(this, "applyPrivacy.contentBlocking", it) }
    }

    private fun buildContentBlocking(level: TrackingProtectionLevel): ContentBlocking.Settings? =
        runCatching {
            when (level) {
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
        }.getOrNull()

    private fun checkIsMainProcess(): Boolean {
        val processName = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                getProcessName()
            } else {
                val pid = Process.myPid()
                val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                am?.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName
            }
        }.getOrNull()
        return processName.isNullOrBlank() || processName == packageName
    }

    companion object {
        private const val TAG = "ShriradhakrishnaAnveshakaAgniApp"
    }
}
