/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.crash.CrashLogger
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ContextMenuTarget
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.SitePermissionPrompt
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.TabManager
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.BrowserScreen
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.CrashRecoveryDialog
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.theme.ShriradhakrishnaAnveshakaAgniTheme
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.vpn.VpnPrivacyManager
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.vpn.WireGuardConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.GeckoSession
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var app: ShriradhakrishnaAnveshakaAgniApp
    private var vpnManager: VpnPrivacyManager? = null
    private var tabManager: TabManager? = null
    private var pendingSitePermission by mutableStateOf<SitePermissionPrompt?>(null)
    private var pendingContextMenu by mutableStateOf<ContextMenuTarget?>(null)
    private var pendingCrashLog by mutableStateOf<String?>(null)
    private var browserReady by mutableStateOf(false)
    private var safeModeRunning by mutableStateOf(false)
    private var pendingAndroidPermCallback: GeckoSession.PermissionDelegate.Callback? = null

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val cb = pendingAndroidPermCallback
        pendingAndroidPermCallback = null
        if (cb != null) {
            runCatching {
                val allGranted = results.values.isNotEmpty() && results.values.all { it }
                if (allGranted) cb.grant() else cb.reject()
            }
        }
    }

    private val pickXpiLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val tm = tabManager
        if (uri != null && tm != null) {
            runCatching { tm.extensionManager.installLocalXpi(uri) }
                .onFailure { err -> toast("Extension import failed: ${err.message}") }
        }
    }

    private val pickThemeXpiLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            lifecycleScope.launch {
                val res = app.themeManager.installThemeFromUri(uri)
                res.onSuccess { theme -> toast(getString(R.string.theme_applied_toast, theme.name)) }
                    .onFailure { err -> toast(getString(R.string.theme_install_failed, err.message ?: "invalid .xpi")) }
            }
        }
    }

    private val pickTabBarImageLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) saveSampledImage(uri, File(filesDir, TAB_BAR_BG_FILENAME), 1920) { path ->
            if (path != null) {
                app.store.updateSettings { it.copy(tabBarBgImagePath = path, tabBarBgVersion = System.currentTimeMillis()) }
                toast(getString(R.string.tab_bar_bg_applied))
            } else toast(getString(R.string.tab_bar_bg_error))
        }
    }

    private val pickHomePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val dir = File(filesDir, "homepage").apply { mkdirs() }
            saveSampledImage(uri, File(dir, "custom_showcase.jpg"), 1600) { path ->
                if (path != null) {
                    app.store.updateSettings { it.copy(homePhotoPath = path, homePhotoVersion = System.currentTimeMillis(), homePhotoDisabled = false) }
                    toast(getString(R.string.home_photo_applied))
                } else toast(getString(R.string.tab_bar_bg_error))
            }
        }
    }

    private val pickWireGuardConfLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val vm = vpnManager
        if (uri != null && vm != null) {
            lifecycleScope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Cannot read .conf file")
                        vm.parseWireGuardConf(raw).getOrThrow()
                    }
                }
                parsed.onSuccess { cfg ->
                    vm.saveWireGuardConfig(cfg)
                    toast("WireGuard .conf imported & validated")
                }.onFailure { err ->
                    toast("Invalid WireGuard .conf: ${err.message}")
                }
            }
        }
    }

    private val exportBookmarksLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val json = app.store.exportBookmarksJson()
                contentResolver.openOutputStream(uri)?.use { out -> out.write(json.toByteArray(Charsets.UTF_8)) }
                toast(getString(R.string.bookmark_added))
            }.onFailure { err -> toast("Export failed: ${err.message}") }
        }
    }

    private val importBookmarksLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val count = app.store.importBookmarksJson(json)
                toast("Imported $count bookmarks")
            }.onFailure { err -> toast("Import failed: ${err.message}") }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        app = application as ShriradhakrishnaAnveshakaAgniApp
        vpnManager = VpnPrivacyManager(this)
        CrashLogger.lastScreen = "MainActivity"
        CrashLogger.lastAction = "onCreate"

        if (CrashLogger.hasCrashLog(this)) {
            pendingCrashLog = CrashLogger.readCrashLog(this)
        } else {
            initBrowser(safeMode = false)
            handleIncomingIntent(intent)
        }

        setContent {
            val settings by app.store.settings.collectAsState()
            ShriradhakrishnaAnveshakaAgniTheme(
                themeMode = settings.themeMode,
                grayscale = settings.grayscaleMode
            ) {
                val crashText = pendingCrashLog
                val tm = tabManager
                if (crashText != null && !browserReady) {
                    CrashRecoveryDialog(
                        crashLog = crashText,
                        onCopyLog = {
                            copyToClipboard(crashText)
                            toast(getString(R.string.crash_log_copied))
                        },
                        onSaveLog = {
                            lifecycleScope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    CrashLogger.saveCrashLogToDownloads(this@MainActivity, crashText)
                                }
                                res.onSuccess { path -> toast(getString(R.string.crash_log_saved, path)) }
                                    .onFailure { err -> toast(getString(R.string.crash_log_save_failed, err.message ?: "error")) }
                            }
                        },
                        onSafeModeStart = {
                            pendingCrashLog = null
                            initBrowser(safeMode = true)
                            handleIncomingIntent(intent)
                        },
                        onDismissAndContinue = {
                            CrashLogger.clearCrashLog(this@MainActivity)
                            pendingCrashLog = null
                            initBrowser(safeMode = false)
                            handleIncomingIntent(intent)
                        }
                    )
                } else if (tm != null) {
                    val activeFirefoxTheme by app.themeManager.activeTheme.collectAsState()
                    val installedThemes by app.themeManager.installedThemes.collectAsState()
                    BrowserScreen(
                        store = app.store,
                        tabManager = tm,
                        activeFirefoxTheme = activeFirefoxTheme,
                        installedThemes = installedThemes,
                        safeModeActive = safeModeRunning,
                        pendingSitePermission = pendingSitePermission,
                        pendingContextMenu = pendingContextMenu,
                        onDismissSitePermission = { pendingSitePermission = null },
                        onDismissContextMenu = { pendingContextMenu = null },
                        onPickLocalXpi = {
                            if (!`in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DeveloperGate.canInstallLocalXpi(app.store.settings.value)) {
                                toast(getString(R.string.local_xpi_locked_toast))
                            } else {
                                runCatching { pickXpiLauncher.launch(arrayOf("application/x-xpinstall", "application/zip", "*/*")) }
                                    .onFailure { toast("Cannot open file picker: ${it.message}") }
                            }
                        },
                        onPickLocalThemeXpi = {
                            if (!`in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DeveloperGate.canInstallLocalXpi(app.store.settings.value)) {
                                toast(getString(R.string.local_xpi_locked_toast))
                            } else {
                                runCatching { pickThemeXpiLauncher.launch(arrayOf("application/x-xpinstall", "application/zip", "*/*")) }
                                    .onFailure { toast("Cannot open theme picker: ${it.message}") }
                            }
                        },
                        onApplyTheme = { themeId ->
                            app.themeManager.applyTheme(themeId)
                            if (themeId == "default") toast(getString(R.string.theme_reset_done))
                        },
                        onDeleteTheme = { themeId -> app.themeManager.deleteTheme(themeId) },
                        onResetTheme = {
                            app.themeManager.resetToDefault()
                            toast(getString(R.string.theme_reset_done))
                        },
                        onPickTabBarImage = {
                            runCatching { pickTabBarImageLauncher.launch(arrayOf("image/*")) }
                                .onFailure { toast("Cannot open image picker: ${it.message}") }
                        },
                        onResetTabBarImage = { resetTabBarBackgroundImage() },
                        onPickHomePhoto = {
                            runCatching { pickHomePhotoLauncher.launch(arrayOf("image/*")) }
                                .onFailure { toast("Cannot open photo picker: ${it.message}") }
                        },
                        onResetHomePhoto = { resetHomePhoto() },
                        onPickWireGuardConf = {
                            runCatching { pickWireGuardConfLauncher.launch(arrayOf("*/*")) }
                                .onFailure { toast("Cannot open .conf picker: ${it.message}") }
                        },
                        onShareWireGuardConf = { cfg -> shareWireGuardConf(cfg) },
                        onExportBookmarks = {
                            runCatching { exportBookmarksLauncher.launch("shriradhakrishna-anveshaka-agni-bookmarks.json") }
                                .onFailure { toast("Export failed: ${it.message}") }
                        },
                        onImportBookmarks = {
                            runCatching { importBookmarksLauncher.launch(arrayOf("application/json", "text/plain")) }
                                .onFailure { toast("Import failed: ${it.message}") }
                        },
                        onApplyPrivacySettings = {
                            runCatching { app.applyPrivacySettings() }
                                .onFailure { toast("Privacy update notice: ${it.message}") }
                            tm.pushProxyConfigToExtension()
                            tm.applyGrayscaleToActivePages()
                        },
                        onLanguageChange = { langTag ->
                            runCatching {
                                app.store.updateSettings { it.copy(languageTag = langTag) }
                                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(langTag))
                            }.onFailure { toast("Language switch notice: ${it.message}") }
                        },
                        onRestartNormalMode = {
                            CrashLogger.clearCrashLog(this@MainActivity)
                            startActivity(Intent(this@MainActivity, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                            })
                            finish()
                        },
                        onQuitApp = {
                            if (app.store.settings.value.deleteOnQuit) {
                                runCatching { tm.nuclearSessionPurge("") }
                            }
                            runCatching { tm.shutdown() }
                            finishAndRemoveTask()
                        },
                        onToast = { msg -> toast(msg) }
                    )
                }
            }
        }
    }

    private fun initBrowser(safeMode: Boolean) {
        if (browserReady && tabManager != null) return
        safeModeRunning = safeMode
        CrashLogger.isSafeModeActive = safeMode
        if (safeMode) app.themeManager.safeRestoreState(forceDefault = true)

        val runtime = app.getOrCreateRuntime(safeMode = safeMode)
        val vm = vpnManager ?: VpnPrivacyManager(this).also { vpnManager = it }
        val tm = TabManager(
            context = this,
            runtime = runtime,
            store = app.store,
            themeManager = app.themeManager,
            vpnManager = vm,
            onSitePermissionPrompt = { prompt ->
                runOnUiThread { if (!isFinishing && !isDestroyed) pendingSitePermission = prompt }
            },
            onAndroidPermissionsRequest = { perms, callback ->
                runOnUiThread {
                    if (isFinishing || isDestroyed) { runCatching { callback.reject() }; return@runOnUiThread }
                    pendingAndroidPermCallback = callback
                    runCatching { requestPermissionsLauncher.launch(perms) }.onFailure {
                        pendingAndroidPermCallback = null
                        runCatching { callback.reject() }
                    }
                }
            },
            onContextMenu = { target ->
                runOnUiThread { if (!isFinishing && !isDestroyed) pendingContextMenu = target }
            },
            onThemeApplied = { },
            onToast = { msg -> runOnUiThread { toast(msg) } }
        )
        runCatching { tm.initializeBridges(safeMode = safeMode) }
            .onFailure { err ->
                CrashLogger.recordNonFatal(this, "MainActivity.initializeBridges", err)
                toast("Startup notice: ${err.message}")
            }
        tabManager = tm
        browserReady = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (browserReady) handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val tm = tabManager ?: return
        val data = intent?.data ?: return
        val scheme = data.scheme?.lowercase().orEmpty()
        val path = data.path?.lowercase().orEmpty()
        runCatching {
            when {
                path.endsWith(".xpi") || intent.type == "application/x-xpinstall" -> {
                    if (`in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DeveloperGate.canInstallLocalXpi(app.store.settings.value)) {
                        tm.extensionManager.installLocalXpi(data)
                    } else {
                        toast(getString(R.string.local_xpi_locked_toast))
                    }
                }
                scheme == "http" || scheme == "https" -> tm.createTab(data.toString(), switchTo = true)
            }
        }.onFailure { err -> toast("Could not handle link: ${err.message}") }
    }

    private fun shareWireGuardConf(cfg: WireGuardConfig) {
        val vm = vpnManager ?: return
        val file = vm.exportWireGuardHandoffFile(cfg) ?: run {
            toast("Unable to export WireGuard config")
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Open in WireGuard"))
        }.onFailure { err -> toast("Handoff failed: ${err.message}") }
    }

    private fun saveSampledImage(uri: Uri, outFile: File, maxDim: Int, onDone: (String?) -> Unit) {
        lifecycleScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("Invalid image")
                    var sample = 1
                    while ((bounds.outWidth / sample) > maxDim || (bounds.outHeight / sample) > maxDim) sample *= 2
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                        ?: error("Decode failed")
                    try {
                        FileOutputStream(outFile).use { out ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
                            out.flush()
                        }
                    } finally {
                        bmp.recycle()
                    }
                    outFile.absolutePath
                }.getOrNull()
            }
            if (!isFinishing && !isDestroyed) onDone(savedPath)
        }
    }

    private fun resetTabBarBackgroundImage() {
        runCatching { File(filesDir, TAB_BAR_BG_FILENAME).takeIf { it.exists() }?.delete() }
        app.store.updateSettings { it.copy(tabBarBgImagePath = null, tabBarBgVersion = 0L) }
        toast(getString(R.string.tab_bar_bg_reset_done))
    }

    private fun resetHomePhoto() {
        runCatching { File(filesDir, "homepage/custom_showcase.jpg").takeIf { it.exists() }?.delete() }
        app.store.updateSettings { it.copy(homePhotoPath = null, homePhotoVersion = 0L, homePhotoDisabled = false) }
        toast(getString(R.string.home_photo_removed))
    }

    private fun copyToClipboard(text: String) {
        runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("crash_log", text))
        }
    }

    private fun toast(message: String) {
        if (isFinishing || isDestroyed) return
        runCatching { Toast.makeText(this, message, Toast.LENGTH_SHORT).show() }
    }

    override fun onDestroy() {
        pendingAndroidPermCallback = null
        if (app.store.settings.value.deleteOnQuit && isFinishing) {
            runCatching { tabManager?.nuclearSessionPurge("") }
        }
        runCatching { tabManager?.shutdown() }
        runCatching { vpnManager?.unregister() }
        tabManager = null
        super.onDestroy()
    }

    companion object {
        private const val TAB_BAR_BG_FILENAME = "tab_bar_bg.jpg"
    }
}
