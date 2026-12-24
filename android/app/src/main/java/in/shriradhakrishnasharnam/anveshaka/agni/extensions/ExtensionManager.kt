/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni.extensions

import android.content.Context
import android.net.Uri
import android.util.Log
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.InstalledExtensionInfo
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.PermissionAuditRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class ExtensionManager(
    private val context: Context,
    private val runtime: GeckoRuntime,
    private val onAgentMessage: (JSONObject) -> Unit,
    val onOpenUrlInTab: (String) -> Unit
) {
    private val controller: WebExtensionController = runtime.webExtensionController
    private val webExtensions = mutableMapOf<String, WebExtension>()
    private var nativePort: WebExtension.Port? = null

    private val _extensions = MutableStateFlow<List<InstalledExtensionInfo>>(emptyList())
    val extensions: StateFlow<List<InstalledExtensionInfo>> = _extensions.asStateFlow()

    private val _pendingAudit = MutableStateFlow<PermissionAuditRequest?>(null)
    val pendingAudit: StateFlow<PermissionAuditRequest?> = _pendingAudit.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _activePopupUrl = MutableStateFlow<String?>(null)
    val activePopupUrl: StateFlow<String?> = _activePopupUrl.asStateFlow()

    init {
        controller.promptDelegate = object : WebExtensionController.PromptDelegate {
            override fun onInstallPromptRequest(
                extension: WebExtension,
                permissions: Array<out String>,
                origins: Array<out String>,
                dataCollectionPermissions: Array<out String>
            ): GeckoResult<WebExtension.PermissionPromptResponse> {
                val result = GeckoResult<WebExtension.PermissionPromptResponse>()
                _pendingAudit.value = PermissionAuditRequest(
                    name = extension.metaData.name ?: extension.id,
                    id = extension.id,
                    permissions = (permissions.toList() + dataCollectionPermissions.toList()),
                    origins = origins.toList(),
                    onApprove = {
                        _pendingAudit.value = null
                        result.complete(WebExtension.PermissionPromptResponse(true, true, false))
                    },
                    onDeny = {
                        _pendingAudit.value = null
                        result.complete(WebExtension.PermissionPromptResponse(false, false, false))
                    }
                )
                return result
            }
        }
    }

    fun installBuiltInDevToolsAgent() {
        controller.installBuiltIn(BUILT_IN_AGENT_URI).accept(
            { ext ->
                if (ext != null) {
                    ext.setMessageDelegate(
                        object : WebExtension.MessageDelegate {
                            override fun onConnect(port: WebExtension.Port) {
                                nativePort = port
                                port.setDelegate(object : WebExtension.PortDelegate {
                                    override fun onPortMessage(message: Any, port: WebExtension.Port) {
                                        val json = when (message) {
                                            is JSONObject -> message
                                            is String -> runCatching { JSONObject(message) }.getOrNull()
                                            else -> null
                                        }
                                        if (json != null) onAgentMessage(json)
                                    }

                                    override fun onDisconnect(port: WebExtension.Port) {
                                        if (nativePort == port) nativePort = null
                                    }
                                })
                            }
                        },
                        NATIVE_APP_ID
                    )
                    Log.i(TAG, "Built-in DevTools agent ready: ${ext.id}")
                    refreshList()
                }
            },
            { err ->
                Log.w(TAG, "Failed to install built-in DevTools agent: ${err?.message}")
            }
        )
    }

    fun sendToDevToolsAgent(payload: JSONObject) {
        runCatching {
            nativePort?.postMessage(payload)
        }.onFailure {
            Log.d(TAG, "Native port unavailable: ${it.message}")
        }
    }

    fun refreshList() {
        runCatching {
            controller.list().accept(
                { list ->
                    runCatching {
                        webExtensions.clear()
                        val mapped = list.orEmpty().mapNotNull { ext ->
                            if (ext == null) return@mapNotNull null
                            val id = ext.id ?: return@mapNotNull null
                            webExtensions[id] = ext
                            val meta = ext.metaData
                            InstalledExtensionInfo(
                                id = id,
                                name = meta?.name?.takeIf { it.isNotBlank() } ?: id,
                                version = meta?.version.orEmpty(),
                                description = meta?.description.orEmpty(),
                                enabled = meta?.enabled ?: true,
                                isBuiltIn = id == BUILT_IN_AGENT_ID,
                                permissions = meta?.requiredPermissions?.toList().orEmpty(),
                                origins = meta?.requiredOrigins?.toList().orEmpty(),
                                optionsPageUrl = meta?.optionsPageUrl,
                                popupUrl = null
                            )
                        }.sortedWith(compareBy({ !it.isBuiltIn }, { it.name.lowercase() }))
                        _extensions.value = mapped
                    }.onFailure { err ->
                        Log.w(TAG, "Failed to map extensions: ${err.message}")
                        _statusMessage.value = "Could not read extension metadata: ${err.message}"
                    }
                },
                { err ->
                    Log.w(TAG, "Failed to list extensions: ${err?.message}")
                    _statusMessage.value = "Extension list unavailable: ${err?.message ?: "unknown error"}"
                }
            )
        }.onFailure { err ->
            Log.w(TAG, "Extension controller error: ${err.message}")
            _statusMessage.value = "Extension manager error: ${err.message}"
        }
    }

    suspend fun installFromAmoOrUrl(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return
        val resolvedUrl = resolveAmoXpiUrl(trimmed)
        withContext(Dispatchers.Main) {
            _statusMessage.value = "Installing $resolvedUrl…"
            controller.install(resolvedUrl).accept(
                { ext ->
                    _statusMessage.value = "Installed: ${ext?.metaData?.name ?: ext?.id.orEmpty()}"
                    refreshList()
                },
                { err ->
                    _statusMessage.value = "Install failed: ${err?.message ?: "unknown error"}"
                }
            )
        }
    }

    fun installLocalXpi(uri: Uri) {
        runCatching {
            val extDir = File(context.cacheDir, "extensions").apply { mkdirs() }
            val outFile = File(extDir, "local_${System.currentTimeMillis()}.xpi")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Cannot open selected .xpi file")
            val fileUri = Uri.fromFile(outFile).toString()
            controller.install(fileUri).accept(
                { ext ->
                    _statusMessage.value = "Installed: ${ext?.metaData?.name ?: ext?.id.orEmpty()}"
                    refreshList()
                },
                { err ->
                    _statusMessage.value = "Install failed: ${err?.message ?: "invalid .xpi package"}"
                }
            )
        }.onFailure { err ->
            _statusMessage.value = "File error: ${err.message}"
        }
    }

    fun setEnabled(id: String, enabled: Boolean) {
        val ext = webExtensions[id] ?: return
        val op = if (enabled) {
            controller.enable(ext, WebExtensionController.EnableSource.USER)
        } else {
            controller.disable(ext, WebExtensionController.EnableSource.USER)
        }
        op.accept(
            { refreshList() },
            { err -> _statusMessage.value = "Toggle failed: ${err?.message}" }
        )
    }

    fun uninstall(id: String) {
        if (id == BUILT_IN_AGENT_ID) return
        val ext = webExtensions[id] ?: return
        controller.uninstall(ext).accept(
            {
                _statusMessage.value = "Removed: ${ext.metaData.name ?: id}"
                refreshList()
            },
            { err -> _statusMessage.value = "Remove failed: ${err?.message}" }
        )
    }

    fun openOptions(id: String) {
        val ext = webExtensions[id] ?: return
        val url = ext.metaData.optionsPageUrl
        if (!url.isNullOrBlank()) {
            onOpenUrlInTab(url)
        } else {
            _statusMessage.value = "No options page declared by ${ext.metaData.name ?: id}"
        }
    }

    fun openPopup(id: String) {
        val ext = webExtensions[id] ?: return
        val url = ext.metaData.optionsPageUrl ?: "moz-extension://${ext.id}/popup.html"
        _activePopupUrl.value = url
    }

    fun dismissPopup() {
        _activePopupUrl.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private suspend fun resolveAmoXpiUrl(input: String): String = withContext(Dispatchers.IO) {
        if (input.endsWith(".xpi", ignoreCase = true) || input.startsWith("file://")) {
            return@withContext input
        }
        // Extract AMO slug from URLs like https://addons.mozilla.org/en-US/android/addon/ublock-origin/
        val slugMatch = Regex("""addons\.mozilla\.org/(?:[^/]+/)?(?:[^/]+/)?addon/([^/?#]+)""").find(input)
        val slug = slugMatch?.groupValues?.get(1) ?: return@withContext input
        runCatching {
            val apiUrl = "https://addons.mozilla.org/api/v5/addons/addon/$slug/"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val fileUrl = json.optJSONObject("current_version")
                ?.optJSONObject("file")
                ?.optString("url")
            if (!fileUrl.isNullOrBlank()) fileUrl else input
        }.getOrDefault(input)
    }

    companion object {
        private const val TAG = "ShriExtensionManager"
        private const val BUILT_IN_AGENT_URI = "resource://android/assets/extensions/shri-devtools-agent/"
        private const val BUILT_IN_AGENT_ID = "shri-devtools-agent@shriradhakrishnasharnam.in"
        private const val NATIVE_APP_ID = "shri_devtools"
    }
}
