/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni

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
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.SitePermissionPrompt
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.TabManager
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.BrowserScreen
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriAnveshakaAgniTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var app: ShriAnveshakaAgniApp
    private lateinit var tabManager: TabManager
    private var pendingSitePermission by mutableStateOf<SitePermissionPrompt?>(null)

    private val pickXpiLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && ::tabManager.isInitialized) {
            runCatching {
                tabManager.extensionManager.installLocalXpi(uri)
            }.onFailure { err ->
                toast("Extension import failed: ${err.message}")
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
                toast("Bookmarks exported")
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

        tabManager = TabManager(
            context = this,
            runtime = app.geckoRuntime,
            store = app.store,
            onSitePermissionPrompt = { prompt ->
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        pendingSitePermission = prompt
                    }
                }
            },
            onToast = { message ->
                runOnUiThread { toast(message) }
            }
        )
        runCatching { tabManager.initializeBridges() }
            .onFailure { err -> toast("Startup notice: ${err.message}") }
        handleIncomingIntent(intent)

        setContent {
            val settings by app.store.settings.collectAsState()
            ShriAnveshakaAgniTheme(
                themeMode = settings.themeMode,
                grayscale = settings.grayscaleMode
            ) {
                BrowserScreen(
                    store = app.store,
                    tabManager = tabManager,
                    pendingSitePermission = pendingSitePermission,
                    onDismissSitePermission = { pendingSitePermission = null },
                    onPickLocalXpi = {
                        runCatching {
                            pickXpiLauncher.launch(arrayOf("application/x-xpinstall", "application/zip", "*/*"))
                        }.onFailure { err ->
                            toast("Cannot open file picker: ${err.message}")
                        }
                    },
                    onPickTabBarImage = {
                        runCatching {
                            pickTabBarImageLauncher.launch(arrayOf("image/*"))
                        }.onFailure { err ->
                            toast("Cannot open image picker: ${err.message}")
                        }
                    },
                    onResetTabBarImage = {
                        resetTabBarBackgroundImage()
                    },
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
                    onToast = { msg -> toast(msg) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (!::tabManager.isInitialized) return
        val data = intent?.data ?: return
        val scheme = data.scheme?.lowercase().orEmpty()
        val path = data.path?.lowercase().orEmpty()
        runCatching {
            when {
                path.endsWith(".xpi") || intent.type == "application/x-xpinstall" -> {
                    tabManager.extensionManager.installLocalXpi(data)
                }
                scheme == "http" || scheme == "https" -> {
                    tabManager.createTab(data.toString(), switchTo = true)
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
                    // Decode bounds first to prevent OOM on large camera photos
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    }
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

    private fun toast(message: String) {
        if (isFinishing || isDestroyed) return
        runCatching {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        if (::tabManager.isInitialized) {
            runCatching { tabManager.shutdown() }
        }
        super.onDestroy()
    }

    companion object {
        private const val TAB_BAR_BG_FILENAME = "tab_bar_bg.jpg"
    }
}
