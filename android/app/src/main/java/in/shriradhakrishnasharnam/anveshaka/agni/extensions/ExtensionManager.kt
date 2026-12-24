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
import `in`.shriradhakrishnasharnam.anveshaka.agni.crash.CrashLogger
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.InstalledExtensionInfo
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.PermissionAuditRequest
import `in`.shriradhakrishnasharnam.anveshaka.agni.themes.AgniFirefoxTheme
import `in`.shriradhakrishnasharnam.anveshaka.agni.themes.FirefoxThemeManager
import `in`.shriradhakrishnasharnam.anveshaka.agni.themes.XpiInspectionResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class ExtensionManager(
    private val context: Context,
    private val runtime: GeckoRuntime,
    private val themeManager: FirefoxThemeManager,
    private val onAgentMessage: (JSONObject) -> Unit,
    val onOpenUrlInTab: (String) -> Unit,
    private val onThemeApplied: (AgniFirefoxTheme) -> Unit = {},
    private val onToast: (String) -> Unit = {}
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val controller: WebExtensionController = runtime.webExtensionController
    private val webExtensions = ConcurrentHashMap<String, WebExtension>()
    private val blobCallbacks = ConcurrentHashMap<String, (Boolean, String?, String?, String?) -> Unit>()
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
        runCatching {
            controller.promptDelegate = object : WebExtensionController.PromptDelegate {
                override fun onInstallPromptRequest(
                    extension: WebExtension,
                    permissions: Array<out String>,
                    origins: Array<out String>,
                    dataCollectionPermissions: Array<out String>
                ): GeckoResult<WebExtension.PermissionPromptResponse> {
                    val result = GeckoResult<WebExtension.PermissionPromptResponse>()
                    val extId = extension.id.orEmpty().ifBlank { "unknown" }
                    val extName = extension.metaData?.name?.takeIf { it.isNotBlank() } ?: extId
                    _pendingAudit.value = PermissionAuditRequest(
                        name = extName,
                        id = extId,
                        permissions = permissions.toList() + dataCollectionPermissions.toList(),
                        origins = origins.toList(),
                        onApprove = {
                            _pendingAudit.value = null
                            runCatching {
                                result.complete(WebExtension.PermissionPromptResponse(true, true, false))
                            }
                        },
                        onDeny = {
                            _pendingAudit.value = null
                            runCatching {
                                result.complete(WebExtension.PermissionPromptResponse(false, false, false))
                            }
                        }
                    )
                    return result
                }
            }
        }.onFailure { err ->
            CrashLogger.recordNonFatal(context, "ExtensionManager.promptDelegate", err)
        }
    }

    fun installBuiltInDevToolsAgent() {
        // Verify asset manifest exists before attempting GeckoView install
        val manifestOk = runCatching {
            context.assets.open("extensions/shri-devtools-agent/manifest.json").use { true }
        }.getOrDefault(false)
        if (!manifestOk) {
            Log.w(TAG, "Built-in DevTools agent assets missing; skipping")
            return
        }

        val attach: (WebExtension?) -> Unit = { ext ->
            if (ext != null) {
                runCatching {
                    ext.setMessageDelegate(
                        object : WebExtension.MessageDelegate {
                            override fun onConnect(port: WebExtension.Port) {
                                nativePort = port
                                port.setDelegate(object : WebExtension.PortDelegate {
                                    override fun onPortMessage(message: Any, port: WebExtension.Port) {
                                        runCatching {
                                            val json = when (message) {
                                                is JSONObject -> message
                                                is String -> JSONObject(message)
                                                else -> null
                                            }
                                            if (json != null) {
                                                if (json.optString("type") == "blob_data") {
                                                    val reqId = json.optString("requestId")
                                                    val cb = blobCallbacks.remove(reqId)
                                                    cb?.invoke(
                                                        json.optBoolean("ok", false),
                                                        json.optString("dataUrl").takeIf { it.isNotBlank() },
                                                        json.optString("mimeType").takeIf { it.isNotBlank() },
                                                        json.optString("error").takeIf { it.isNotBlank() }
                                                    )
                                                } else {
                                                    onAgentMessage(json)
                                                }
                                            }
                                        }.onFailure { err ->
                                            Log.w(TAG, "Agent message error: ${err.message}")
                                        }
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
                }.onFailure { err ->
                    CrashLogger.recordNonFatal(context, "ExtensionManager.attachAgent", err)
                }
            }
        }

        runCatching {
            controller.ensureBuiltIn(BUILT_IN_AGENT_URI, BUILT_IN_AGENT_ID).accept(
                { ext -> attach(ext) },
                { err ->
                    Log.w(TAG, "ensureBuiltIn failed, trying installBuiltIn: ${err?.message}")
                    runCatching {
                        controller.installBuiltIn(BUILT_IN_AGENT_URI).accept(
                            { fallbackExt -> attach(fallbackExt) },
                            { fallbackErr ->
                                CrashLogger.recordNonFatal(context, "ExtensionManager.installBuiltIn", fallbackErr)
                            }
                        )
                    }.onFailure { syncErr ->
                        CrashLogger.recordNonFatal(context, "ExtensionManager.installBuiltIn.sync", syncErr)
                    }
                }
            )
        }.onFailure { err ->
            CrashLogger.recordNonFatal(context, "ExtensionManager.ensureBuiltIn.sync", err)
        }
    }

    fun sendToDevToolsAgent(payload: JSONObject) {
        runCatching {
            nativePort?.postMessage(payload)
        }.onFailure {
            Log.d(TAG, "Native port unavailable: ${it.message}")
        }
    }

    fun extractBlobAsDataUrl(
        tabUrl: String,
        blobUrl: String,
        onResult: (ok: Boolean, dataUrl: String?, mimeType: String?, error: String?) -> Unit
    ) {
        if (nativePort == null) {
            onResult(false, null, null, "Blob extraction agent unavailable (try exiting Safe Mode)")
            return
        }
        val reqId = UUID.randomUUID().toString()
        blobCallbacks[reqId] = onResult
        val payload = JSONObject()
            .put("type", "extract_blob")
            .put("requestId", reqId)
            .put("tabUrl", tabUrl)
            .put("blobUrl", blobUrl)
        runCatching {
            nativePort?.postMessage(payload)
        }.onFailure { err ->
            blobCallbacks.remove(reqId)
            onResult(false, null, null, err.message ?: "Failed to request blob data")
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
        val resolved = resolveAmoDownloadInfo(trimmed)
        withContext(Dispatchers.Main) {
            _statusMessage.value = "Inspecting ${resolved.url}…"
        }
        installXpiFromUrl(resolved.url, forceThemeHint = resolved.isStaticTheme)
    }

    fun installXpiFromUrlAsync(url: String) {
        ioScope.launch {
            val resolved = resolveAmoDownloadInfo(url.trim())
            installXpiFromUrl(resolved.url, forceThemeHint = resolved.isStaticTheme)
        }
    }

    private suspend fun installXpiFromUrl(url: String, forceThemeHint: Boolean = false) {
        val tempFile = withContext(Dispatchers.IO) {
            runCatching {
                val cacheDir = File(context.cacheDir, "extensions").apply { mkdirs() }
                val dest = File(cacheDir, "dl_${System.currentTimeMillis()}.xpi")
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Android; GeckoView) ShriAnveshakaAgni"
                    )
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) error("HTTP $code")
                    conn.inputStream.use { input ->
                        FileOutputStream(dest).use { out ->
                            copyWithCap(input, out, MAX_XPI_BYTES)
                        }
                    }
                } finally {
                    runCatching { conn.disconnect() }
                }
                dest
            }
        }

        val downloaded = tempFile.getOrNull()
        if (downloaded == null) {
            val errMsg = tempFile.exceptionOrNull()?.message ?: "Download failed"
            withContext(Dispatchers.Main) {
                _statusMessage.value = "Install failed: $errMsg"
                onToast("Install failed: $errMsg")
            }
            return
        }

        routeInspectedXpiFile(downloaded, forceThemeHint = forceThemeHint)
    }

    fun installLocalXpi(uri: Uri) {
        ioScope.launch {
            val tempResult = withContext(Dispatchers.IO) {
                runCatching {
                    val extDir = File(context.cacheDir, "extensions").apply { mkdirs() }
                    val outFile = File(extDir, "local_${System.currentTimeMillis()}.xpi")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(outFile).use { output ->
                            copyWithCap(input, output, MAX_XPI_BYTES)
                        }
                    } ?: error("Cannot open selected .xpi file")
                    outFile
                }
            }
            val file = tempResult.getOrNull()
            if (file == null) {
                val msg = tempResult.exceptionOrNull()?.message ?: "Cannot read .xpi file"
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "File error: $msg"
                    onToast("File error: $msg")
                }
                return@launch
            }
            routeInspectedXpiFile(file, forceThemeHint = false)
        }
    }

    private suspend fun routeInspectedXpiFile(file: File, forceThemeHint: Boolean) {
        val inspection = withContext(Dispatchers.IO) { FirefoxThemeManager.inspectXpiType(file) }
        when (inspection) {
            is XpiInspectionResult.Theme -> {
                val res = themeManager.installThemeFromXpi(file)
                runCatching { file.delete() }
                withContext(Dispatchers.Main) {
                    res.onSuccess { theme ->
                        _statusMessage.value = "Theme applied: ${theme.name}"
                        onThemeApplied(theme)
                        onToast("Theme applied: ${theme.name}")
                    }.onFailure { err ->
                        _statusMessage.value = "Theme install failed: ${err.message}"
                        onToast("Theme install failed: ${err.message}")
                    }
                }
            }
            is XpiInspectionResult.Extension -> {
                if (forceThemeHint) {
                    val res = themeManager.installThemeFromXpi(file)
                    runCatching { file.delete() }
                    withContext(Dispatchers.Main) {
                        res.onSuccess { theme ->
                            _statusMessage.value = "Theme applied: ${theme.name}"
                            onThemeApplied(theme)
                            onToast("Theme applied: ${theme.name}")
                        }.onFailure { err ->
                            _statusMessage.value = "Theme install failed: ${err.message}"
                            onToast("Theme install failed: ${err.message}")
                        }
                    }
                    return
                }
                val fileUri = Uri.fromFile(file).toString()
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Installing extension…"
                    runCatching {
                        controller.install(fileUri).accept(
                            { ext ->
                                val name = ext?.metaData?.name ?: ext?.id.orEmpty()
                                _statusMessage.value = "Installed: $name"
                                onToast("Installed: $name")
                                runCatching { file.delete() }
                                refreshList()
                            },
                            { err ->
                                val msg = err?.message ?: "invalid .xpi package"
                                _statusMessage.value = "Install failed: $msg"
                                onToast("Install failed: $msg")
                                runCatching { file.delete() }
                            }
                        )
                    }.onFailure { err ->
                        _statusMessage.value = "Install error: ${err.message}"
                        onToast("Install error: ${err.message}")
                        runCatching { file.delete() }
                    }
                }
            }
            is XpiInspectionResult.Invalid -> {
                runCatching { file.delete() }
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Invalid .xpi: ${inspection.reason}"
                    onToast("Invalid .xpi: ${inspection.reason}")
                }
            }
        }
    }

    fun setEnabled(id: String, enabled: Boolean) {
        val ext = webExtensions[id] ?: return
        runCatching {
            val op = if (enabled) {
                controller.enable(ext, WebExtensionController.EnableSource.USER)
            } else {
                controller.disable(ext, WebExtensionController.EnableSource.USER)
            }
            op.accept(
                { refreshList() },
                { err -> _statusMessage.value = "Toggle failed: ${err?.message}" }
            )
        }.onFailure { err ->
            _statusMessage.value = "Toggle failed: ${err.message}"
        }
    }

    fun uninstall(id: String) {
        if (id == BUILT_IN_AGENT_ID) return
        val ext = webExtensions[id] ?: return
        runCatching {
            controller.uninstall(ext).accept(
                {
                    _statusMessage.value = "Removed: ${ext.metaData?.name ?: id}"
                    refreshList()
                },
                { err -> _statusMessage.value = "Remove failed: ${err?.message}" }
            )
        }.onFailure { err ->
            _statusMessage.value = "Remove failed: ${err.message}"
        }
    }

    fun openOptions(id: String) {
        val ext = webExtensions[id] ?: return
        val url = ext.metaData?.optionsPageUrl
        if (!url.isNullOrBlank()) {
            onOpenUrlInTab(url)
        } else {
            _statusMessage.value = "No options page declared by ${ext.metaData?.name ?: id}"
        }
    }

    fun openPopup(id: String) {
        val ext = webExtensions[id] ?: return
        val url = ext.metaData?.optionsPageUrl ?: "moz-extension://${ext.id}/popup.html"
        _activePopupUrl.value = url
    }

    fun dismissPopup() {
        _activePopupUrl.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private data class AmoResolvedInfo(val url: String, val isStaticTheme: Boolean)

    private suspend fun resolveAmoDownloadInfo(input: String): AmoResolvedInfo =
        withContext(Dispatchers.IO) {
            if (input.endsWith(".xpi", ignoreCase = true) || input.startsWith("file://")) {
                return@withContext AmoResolvedInfo(input, false)
            }
            val slugMatch = Regex("""addons\.mozilla\.org/(?:[^/]+/)?(?:[^/]+/)?addon/([^/?#]+)""")
                .find(input)
            val slug = slugMatch?.groupValues?.get(1) ?: return@withContext AmoResolvedInfo(input, false)
            runCatching {
                val apiUrl = "https://addons.mozilla.org/api/v5/addons/addon/$slug/"
                val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 10_000
                }
                val body = try {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    runCatching { conn.disconnect() }
                }
                val json = JSONObject(body)
                val type = json.optString("type").lowercase()
                val fileUrl = json.optJSONObject("current_version")
                    ?.optJSONObject("file")
                    ?.optString("url")
                if (!fileUrl.isNullOrBlank()) {
                    AmoResolvedInfo(fileUrl, type == "statictheme")
                } else {
                    AmoResolvedInfo(input, type == "statictheme")
                }
            }.getOrDefault(AmoResolvedInfo(input, false))
        }

    private fun copyWithCap(input: java.io.InputStream, output: java.io.OutputStream, maxBytes: Long) {
        val buf = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val n = input.read(buf)
            if (n == -1) break
            total += n
            if (total > maxBytes) error("Extension exceeds ${maxBytes / (1024 * 1024)} MB safety limit")
            output.write(buf, 0, n)
        }
    }

    companion object {
        private const val TAG = "ShriExtensionManager"
        private const val BUILT_IN_AGENT_URI = "resource://android/assets/extensions/shri-devtools-agent/"
        private const val BUILT_IN_AGENT_ID = "shri-devtools-agent@shriradhakrishnasharnam.in"
        private const val NATIVE_APP_ID = "shri_devtools"
        private const val MAX_XPI_BYTES = 50L * 1024L * 1024L
    }
}
