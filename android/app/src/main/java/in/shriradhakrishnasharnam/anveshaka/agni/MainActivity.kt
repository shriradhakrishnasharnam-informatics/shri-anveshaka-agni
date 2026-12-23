/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni

import android.content.Intent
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
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.SitePermissionPrompt
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.TabManager
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.BrowserScreen
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriAnveshakaAgniTheme

class MainActivity : AppCompatActivity() {

    private lateinit var app: ShriAnveshakaAgniApp
    private lateinit var tabManager: TabManager
    private var pendingSitePermission by mutableStateOf<SitePermissionPrompt?>(null)

    private val pickXpiLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            tabManager.extensionManager.installLocalXpi(uri)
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
                runOnUiThread { pendingSitePermission = prompt }
            },
            onToast = { message ->
                runOnUiThread { toast(message) }
            }
        )
        tabManager.initializeBridges()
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
                        pickXpiLauncher.launch(arrayOf("application/x-xpinstall", "application/zip", "*/*"))
                    },
                    onExportBookmarks = {
                        exportBookmarksLauncher.launch("shri-anveshaka-agni-bookmarks.json")
                    },
                    onImportBookmarks = {
                        importBookmarksLauncher.launch(arrayOf("application/json", "text/plain"))
                    },
                    onApplyPrivacySettings = { app.applyPrivacySettings() },
                    onLanguageChange = { langTag ->
                        app.store.updateSettings { it.copy(languageTag = langTag) }
                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(langTag)
                        )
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
        val data = intent?.data ?: return
        val scheme = data.scheme?.lowercase().orEmpty()
        val path = data.path?.lowercase().orEmpty()
        when {
            path.endsWith(".xpi") || intent.type == "application/x-xpinstall" -> {
                tabManager.extensionManager.installLocalXpi(data)
            }
            scheme == "http" || scheme == "https" -> {
                tabManager.createTab(data.toString(), switchTo = true)
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        tabManager.shutdown()
        super.onDestroy()
    }
}
