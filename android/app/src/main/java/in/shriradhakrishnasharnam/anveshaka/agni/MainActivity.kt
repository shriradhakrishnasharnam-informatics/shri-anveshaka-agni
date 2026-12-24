/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni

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
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import `in`.shriradhakrishnasharnam.anveshaka.agni.crash.CrashLogger
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.ContextMenuTarget
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.SitePermissionPrompt
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.TabManager
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.BrowserScreen
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.CrashRecoveryDialog
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriAnveshakaAgniTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.GeckoSession
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var app: ShriAnveshakaAgniApp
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
            runCatching {
                tm.extensionManager.installLocalXpi(uri)
            }.onFailure { err ->
                toast("Extension import failed: ${err.message}")
            }
        }
    }

    private val pickThemeXpiLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            lifecycleScope.launch {
                val res = app.themeManager.installThemeFromUri(uri)
                res.onSuccess { theme ->
                    toast(getString(R.string.theme_applied_toast, theme.name))
                }.onFailure { err ->
                    toast(getString(R.string.theme_install_failed, err.message ?: "invalid .xpi"))
                }
            }
        }
    }

    private val pickTabBarImageLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            saveTabBarBackgroundImage(uri)
        }
    }

    private val exportBookmarksLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val json = app.store.exportBookmarksJson()
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                toast(getString(R.string.bookmark_added))
            }.onFailure { err ->
                toast("Export failed: ${err.message}")
            }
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
            }.onFailure { err ->
                toast("Import failed: ${err.message}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        app = application as ShriAnveshakaAgniApp
        CrashLogger.lastScreen = "MainActivity"
        CrashLogger.lastAction = "onCreate"

        // If a previous crash log exists, prompt user BEFORE initializing extensions/CDP/themes
        if (CrashLogger.hasCrashLog(this)) {
            pendingCrashLog = CrashLogger.readCrashLog(this)
        } else {
            initBrowser(safeMode = false)
            handleIncomingIntent(intent)
        }

        setContent {
            val settings by app.store.settings.collectAsState()
            ShriAnveshakaAgniTheme(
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
                                res.onSuccess { path ->
                                    toast(getString(R.string.crash_log_saved, path))
                                }.onFailure { err ->
                                    toast(getString(R.string.crash_log_save_failed, err.message ?: "error"))
                                }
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
                            runCatching {
                                pickXpiLauncher.launch(arrayOf("application/x-xpinstall", "application/zip", "*/*"))
                            }.onFailure { err ->
                                toast("Cannot open file picker: ${err.message}")
                            }
                        },
                        onPickLocalThemeXpi = {
                            runCatching {
                                pickThemeXpiLauncher.launch(arrayOf("application/x-xpinstall", "application/zip", "*/*"))
                            }.onFailure { err ->
                                toast("Cannot open theme picker: ${err.message}")
                            }
                        },
                        onApplyTheme = { themeId ->
                            app.themeManager.applyTheme(themeId)
                            if (themeId == "default") {
                                toast(getString(R.string.theme_reset_done))
                            }
                        },
                        onDeleteTheme = { themeId ->
                            app.themeManager.deleteTheme(themeId)
                        },
                        onResetTheme = {
                            app.themeManager.resetToDefault()
                            toast(getString(R.string.theme_reset_done))
                        },
                        onPickTabBarImage = {
                            runCatching {
                                pickTabBarImageLauncher.launch(arrayOf("image/*"))
                            }.onFailure { err ->
                                toast("Cannot open image picker: ${err.message}")
                            }
                        },
                        onResetTabBarImage = { resetTabBarBackgroundImage() },
                        onExportBookmarks = {
                            runCatching {
                                exportBookmarksLauncher.launch("shri-anveshaka-agni-bookmarks.json")
                            }.onFailure { err ->
                                toast("Export failed: ${err.message}")
                            }
                        },
                        onImportBookmarks = {
                            runCatching {
                                importBookmarksLauncher.launch(arrayOf("application/json", "text/plain"))
                            }.onFailure { err ->
                                toast("Import failed: ${err.message}")
                            }
                        },
                        onApplyPrivacySettings = {
                            runCatching { app.applyPrivacySettings() }
                                .onFailure { err -> toast("Privacy update notice: ${err.message}") }
                        },
                        onLanguageChange = { langTag ->
                            runCatching {
                                app.store.updateSettings { it.copy(languageTag = langTag) }
                                AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.forLanguageTags(langTag)
                                )
                            }.onFailure { err ->
                                toast("Language switch notice: ${err.message}")
                            }
                        },
                        onRestartNormalMode = {
                            CrashLogger.clearCrashLog(this@MainActivity)
                            val restart = Intent(this@MainActivity, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            startActivity(restart)
                            finish()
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
        CrashLogger.lastAction = "initBrowser(safeMode=$safeMode)"

        if (safeMode) {
            app.themeManager.safeRestoreState(forceDefault = true)
        }

        val runtime = app.getOrCreateRuntime(safeMode = safeMode)
        val tm = TabManager(
            context = this,
            runtime = runtime,
            store = app.store,
            themeManager = app.themeManager,
            onSitePermissionPrompt = { prompt ->
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        pendingSitePermission = prompt
                    }
                }
            },
            onAndroidPermissionsRequest = { perms, callback ->
                runOnUiThread {
                    if (isFinishing || isDestroyed) {
                        runCatching { callback.reject() }
                        return@runOnUiThread
                    }
                    pendingAndroidPermCallback = callback
                    runCatching {
                        requestPermissionsLauncher.launch(perms)
                    }.onFailure {
                        pendingAndroidPermCallback = null
                        runCatching { callback.reject() }
                    }
                }
            },
            onContextMenu = { target ->
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        pendingContextMenu = target
                    }
                }
            },
            onThemeApplied = { _ ->
                // StateFlow automatically updates Compose UI
            },
            onToast = { message ->
                runOnUiThread { toast(message) }
            }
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
        if (browserReady) {
            handleIncomingIntent(intent)
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val tm = tabManager ?: return
        val data = intent?.data ?: return
        val scheme = data.scheme?.lowercase().orEmpty()
        val path = data.path?.lowercase().orEmpty()
        runCatching {
            when {
                path.endsWith(".xpi") || intent.type == "application/x-xpinstall" -> {
                    tm.extensionManager.installLocalXpi(data)
                }
                scheme == "http" || scheme == "https" -> {
                    tm.createTab(data.toString(), switchTo = true)
                }
            }
        }.onFailure { err ->
            toast("Could not handle link: ${err.message}")
        }
    }

    private fun saveTabBarBackgroundImage(uri: Uri) {
        lifecycleScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val outFile = File(filesDir, TAB_BAR_BG_FILENAME)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    }
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("Invalid image dimensions")
                    var sample = 1
                    val maxDim = 1920
                    while ((bounds.outWidth / sample) > maxDim || (bounds.outHeight / sample) > maxDim) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    val bmp = contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, opts)
                    } ?: error("Invalid image")

                    try {
                        FileOutputStream(outFile).use { out ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
                            out.flush()
                        }
                    } finally {
                        bmp.recycle()
                    }
                    outFile.absolutePath
                }.getOrNull()
            }

            if (!isFinishing && !isDestroyed) {
                if (savedPath != null) {
                    app.store.updateSettings {
                        it.copy(
                            tabBarBgImagePath = savedPath,
                            tabBarBgVersion = System.currentTimeMillis()
                        )
                    }
                    toast(getString(R.string.tab_bar_bg_applied))
                } else {
                    toast(getString(R.string.tab_bar_bg_error))
                }
            }
        }
    }

    private fun resetTabBarBackgroundImage() {
        runCatching {
            val f = File(filesDir, TAB_BAR_BG_FILENAME)
            if (f.exists()) f.delete()
        }
        app.store.updateSettings {
            it.copy(tabBarBgImagePath = null, tabBarBgVersion = 0L)
        }
        toast(getString(R.string.tab_bar_bg_reset_done))
    }

    private fun copyToClipboard(text: String) {
        runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("crash_log", text))
        }
    }

    private fun toast(message: String) {
        if (isFinishing || isDestroyed) return
        runCatching {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        pendingAndroidPermCallback = null
        runCatching { tabManager?.shutdown() }
        tabManager = null
        super.onDestroy()
    }

    companion object {
        private const val TAB_BAR_BG_FILENAME = "tab_bar_bg.jpg"
    }
}
