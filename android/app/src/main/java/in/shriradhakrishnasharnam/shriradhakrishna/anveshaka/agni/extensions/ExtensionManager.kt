/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.extensions

import android.content.Context
import android.net.Uri
import android.util.Log
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.crash.CrashLogger
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.InstalledExtensionInfo
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.PermissionAuditRequest
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.themes.AgniFirefoxTheme
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.themes.FirefoxThemeManager
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.themes.XpiInspectionResult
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
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class ActiveExtensionPopup(
    val extensionId: String,
    val title: String,
    val session: GeckoSession
)

class ExtensionManager(
    private val context: Context,
    private val runtime: GeckoRuntime,
    private val themeManager: FirefoxThemeManager,
    private val onAgentMessage: (type: String, reqId: String, payload: JSONObject) -> Unit,
    val onOpenUrlInTab: (String) -> Unit,
    private val onThemeApplied: (AgniFirefoxTheme) -> Unit = {},
    private val onToast: (String) -> Unit = {}
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val controller: WebExtensionController = runtime.webExtensionController
    private val webExtensions = ConcurrentHashMap<String, WebExtension>()
    private val defaultBrowserActions = ConcurrentHashMap<String, WebExtension.Action>()
    private val defaultPageActions = ConcurrentHashMap<String, WebExtension.Action>()
    private val sessionBrowserActions = ConcurrentHashMap<Pair<GeckoSession, String>, WebExtension.Action>()
    private val sessionPageActions = ConcurrentHashMap<Pair<GeckoSession, String>, WebExtension.Action>()
    private val responseCallbacks = ConcurrentHashMap<String, (JSONObject) -> Unit>()
    private var builtInExtension: WebExtension? = null
    private var nativePort: WebExtension.Port? = null
    private val attachedSessions = ConcurrentHashMap.newKeySet<GeckoSession>()

    private val _extensions = MutableStateFlow<List<InstalledExtensionInfo>>(emptyList())
    val extensions: StateFlow<List<InstalledExtensionInfo>> = _extensions.asStateFlow()

    private val _pendingAudit = MutableStateFlow<PermissionAuditRequest?>(null)
    val pendingAudit: StateFlow<PermissionAuditRequest?> = _pendingAudit.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _agentReady = MutableStateFlow(false)
    val agentReady: StateFlow<Boolean> = _agentReady.asStateFlow()

    private val _activePopup = MutableStateFlow<ActiveExtensionPopup?>(null)
    val activePopup: StateFlow<ActiveExtensionPopup?> = _activePopup.asStateFlow()

    private val _installingSlugs = MutableStateFlow<Set<String>>(emptySet())
    val installingSlugs: StateFlow<Set<String>> = _installingSlugs.asStateFlow()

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

    private fun createActionDelegate(): WebExtension.ActionDelegate =
        object : WebExtension.ActionDelegate {
            override fun onBrowserAction(
                extension: WebExtension,
                session: GeckoSession?,
                action: WebExtension.Action
            ) {
                val id = extension.id ?: return
                if (session == null) {
                    defaultBrowserActions[id] = action
                } else {
                    sessionBrowserActions[session to id] = action
                }
            }

            override fun onPageAction(
                extension: WebExtension,
                session: GeckoSession?,
                action: WebExtension.Action
            ) {
                val id = extension.id ?: return
                if (session == null) {
                    defaultPageActions[id] = action
                } else {
                    sessionPageActions[session to id] = action
                }
            }

            override fun onTogglePopup(
                extension: WebExtension,
                action: WebExtension.Action
            ): GeckoResult<GeckoSession> = openPopupSessionFor(extension)

            override fun onOpenPopup(
                extension: WebExtension,
                action: WebExtension.Action
            ): GeckoResult<GeckoSession> = openPopupSessionFor(extension)
        }

    private fun openPopupSessionFor(extension: WebExtension): GeckoResult<GeckoSession> {
        dismissPopup()
        val extId = extension.id.orEmpty()
        val extName = extension.metaData?.name?.takeIf { it.isNotBlank() } ?: extId
        val popupSession = GeckoSession()
        popupSession.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onCloseRequest(session: GeckoSession) {
                dismissPopup()
            }
        }
        popupSession.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
                if (uri.startsWith("http") || uri.startsWith("moz-extension:")) {
                    dismissPopup()
                    onOpenUrlInTab(uri)
                }
                return null
            }
        }
        runCatching { popupSession.open(runtime) }
        _activePopup.value = ActiveExtensionPopup(extId, extName, popupSession)
        return GeckoResult.fromValue(popupSession)
    }

    fun dismissPopup() {
        val current = _activePopup.value
        _activePopup.value = null
        if (current != null) {
            runCatching { current.session.close() }
        }
    }

    fun setActiveTabSession(activeSession: GeckoSession?, allSessions: Collection<GeckoSession>) {
        allSessions.forEach { s ->
            runCatching { controller.setTabActive(s, s === activeSession) }
        }
    }

    fun openExtensionAction(id: String, activeSession: GeckoSession?) {
        val ext = webExtensions[id] ?: run {
            onToast("Extension not loaded yet")
            return
        }
        if (activeSession != null) {
            runCatching { controller.setTabActive(activeSession, true) }
        }

        // Prefer the active tab's specific action, then fall back to default browserAction / pageAction
        val action = (activeSession?.let { sessionBrowserActions[it to id] }
            ?: defaultBrowserActions[id]
            ?: activeSession?.let { sessionPageActions[it to id] }
            ?: defaultPageActions[id])

        if (action != null) {
            runCatching { action.click() }
                .onFailure { err -> onToast("Popup error: ${err.message}") }
            return
        }

        // Fallback only if extension truly has no browserAction/pageAction registered
        val opts = ext.metaData?.optionsPageUrl
        if (!opts.isNullOrBlank()) {
            onOpenUrlInTab(opts)
        } else {
            onToast("No popup action provided by ${ext.metaData?.name ?: id}")
        }
    }

    private fun createMessageDelegate(): WebExtension.MessageDelegate =
        object : WebExtension.MessageDelegate {
            override fun onConnect(port: WebExtension.Port) {
                nativePort = port
                _agentReady.value = true
                port.setDelegate(object : WebExtension.PortDelegate {
                    override fun onPortMessage(message: Any, port: WebExtension.Port) {
                        handleRawAgentMessage(message)
                    }

                    override fun onDisconnect(port: WebExtension.Port) {
                        if (nativePort == port) {
                            nativePort = null
                            _agentReady.value = false
                        }
                    }
                })
            }

            override fun onMessage(
                nativeApp: String,
                message: Any,
                sender: WebExtension.MessageSender
            ): GeckoResult<Any>? {
                handleRawAgentMessage(message)
                return null
            }
        }

    private fun handleRawAgentMessage(message: Any) {
        runCatching {
            val json = when (message) {
                is JSONObject -> message
                is String -> JSONObject(message)
                else -> return
            }
            val type = json.optString("type")
            val reqId = json.optString("id")
            val payload = json.optJSONObject("payload") ?: JSONObject()

            if (type == "agent_ready") {
                _agentReady.value = true
            }
            if (type == "install_amo_theme") {
                val xpiUrl = payload.optString("xpiUrl")
                if (xpiUrl.isNotBlank()) {
                    installXpiFromUrlAsync(xpiUrl, forceThemeHint = true)
                }
                return
            }
            if (reqId.isNotBlank()) {
                responseCallbacks.remove(reqId)?.invoke(payload)
            }
            onAgentMessage(type, reqId, payload)
        }.onFailure { err ->
            Log.w(TAG, "Agent message parse error: ${err.message}")
        }
    }

    fun installBuiltInDevToolsAgent(onReady: () -> Unit = {}) {
        val manifestOk = runCatching {
            context.assets.open("extensions/shriradhakrishna-devtools-agent/manifest.json").use { true }
        }.getOrDefault(false)
        if (!manifestOk) {
            Log.w(TAG, "Built-in extension assets missing; skipping")
            return
        }

        // Remove legacy pre-rebrand extension ID silently if present so only one bridge runs.
        runCatching {
            controller.list().accept(
                { list ->
                    list.orEmpty()
                        .filterNotNull()
                        .filter { it.id == LEGACY_BUILT_IN_AGENT_ID }
                        .forEach { oldExt ->
                            runCatching {
                                controller.uninstall(oldExt).accept({}, {})
                            }
                        }
                },
                {}
            )
        }

        val attach: (WebExtension?) -> Unit = { ext ->
            if (ext != null) {
                builtInExtension = ext
                runCatching {
                    ext.setMessageDelegate(createMessageDelegate(), NATIVE_APP_ID)
                }.onFailure { err ->
                    CrashLogger.recordNonFatal(context, "ExtensionManager.bgDelegate", err)
                }
                attachedSessions.forEach { session -> attachSessionDelegateInternal(session, ext) }
                refreshList()
                onReady()
            }
        }

        runCatching {
            controller.ensureBuiltIn(BUILT_IN_AGENT_URI, BUILT_IN_AGENT_ID).accept(
                { ext -> attach(ext) },
                { err ->
                    Log.w(TAG, "ensureBuiltIn failed, trying installBuiltIn: ${err?.message}")
                    runCatching {
                        controller.installBuiltIn(BUILT_IN_AGENT_URI).accept(
                            { fallback -> attach(fallback) },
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

    fun attachSessionDelegate(session: GeckoSession) {
        attachedSessions.add(session)
        builtInExtension?.let { ext -> attachSessionDelegateInternal(session, ext) }
        webExtensions.values.filter { it.id != BUILT_IN_AGENT_ID }.forEach { ext ->
            attachActionDelegateToSession(session, ext)
        }
    }

    fun detachSessionDelegate(session: GeckoSession) {
        attachedSessions.remove(session)
        sessionBrowserActions.keys.removeIf { it.first === session }
        sessionPageActions.keys.removeIf { it.first === session }
    }

    private fun attachSessionDelegateInternal(session: GeckoSession, ext: WebExtension) {
        runCatching {
            session.webExtensionController.setMessageDelegate(ext, createMessageDelegate(), NATIVE_APP_ID)
        }.onFailure { err ->
            Log.d(TAG, "Session messageDelegate attach skipped: ${err.message}")
        }
    }

    private fun attachActionDelegateToSession(session: GeckoSession, ext: WebExtension) {
        runCatching {
            session.webExtensionController.setActionDelegate(ext, createActionDelegate())
        }.onFailure { err ->
            Log.d(TAG, "Session actionDelegate attach skipped: ${err.message}")
        }
    }

    private fun bindExtensionActions(ext: WebExtension) {
        if (ext.id == BUILT_IN_AGENT_ID) return
        runCatching { ext.setActionDelegate(createActionDelegate()) }
        attachedSessions.forEach { session -> attachActionDelegateToSession(session, ext) }
    }

    fun sendCommand(
        type: String,
        payload: JSONObject = JSONObject(),
        tabId: String = "",
        onReply: ((JSONObject) -> Unit)? = null
    ): Boolean {
        val port = nativePort ?: run {
            onReply?.invoke(
                JSONObject()
                    .put("ok", false)
                    .put("error", "Extension bridge not connected (try exiting Safe Mode or reloading)")
            )
            return false
        }
        val reqId = UUID.randomUUID().toString()
        if (onReply != null) {
            responseCallbacks[reqId] = onReply
        }
        val message = JSONObject()
            .put("id", reqId)
            .put("tabId", tabId)
            .put("type", type)
            .put("payload", payload)
        return runCatching {
            port.postMessage(message)
            true
        }.getOrElse { err ->
            responseCallbacks.remove(reqId)
            onReply?.invoke(JSONObject().put("ok", false).put("error", err.message ?: "postMessage failed"))
            false
        }
    }

    fun extractBlobAsDataUrl(
        tabUrl: String,
        blobUrl: String,
        onResult: (ok: Boolean, dataUrl: String?, mimeType: String?, error: String?) -> Unit
    ) {
        val payload = JSONObject()
            .put("tabUrl", tabUrl)
            .put("blobUrl", blobUrl)
        sendCommand("extract_blob", payload) { res ->
            onResult(
                res.optBoolean("ok", false),
                res.optString("dataUrl").takeIf { it.isNotBlank() },
                res.optString("mimeType").takeIf { it.isNotBlank() },
                res.optString("error").takeIf { it.isNotBlank() }
            )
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
                            bindExtensionActions(ext)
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

    fun installXpiFromUrlAsync(url: String, forceThemeHint: Boolean = false) {
        ioScope.launch {
            val resolved = resolveAmoDownloadInfo(url.trim())
            installXpiFromUrl(resolved.url, forceThemeHint = forceThemeHint || resolved.isStaticTheme)
        }
    }

    fun installStoreAddon(item: StoreExtensionItem) {
        if (_installingSlugs.value.contains(item.slug)) return
        ioScope.launch {
            _installingSlugs.value = _installingSlugs.value + item.slug
            try {
                val targetInput = item.xpiUrl.ifBlank {
                    "https://addons.mozilla.org/en-US/android/addon/${item.slug}/"
                }
                val resolved = resolveAmoDownloadInfo(targetInput)
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Installing ${item.name}…"
                }
                installXpiFromUrl(resolved.url, forceThemeHint = resolved.isStaticTheme)
            } finally {
                _installingSlugs.value = _installingSlugs.value - item.slug
            }
        }
    }

    private suspend fun installXpiFromUrl(url: String, forceThemeHint: Boolean = false) {
        withContext(Dispatchers.Main) { onToast("Downloading .xpi package…") }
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
                        "Mozilla/5.0 (X11; Linux x86_64; rv:162.0) Gecko/20100101 Firefox/162.0"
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
            is XpiInspectionResult.Theme -> applyThemeFile(file)
            is XpiInspectionResult.Extension -> {
                if (forceThemeHint) {
                    applyThemeFile(file)
                    return
                }
                val fileUri = Uri.fromFile(file).toString()
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "Installing extension…"
                    runCatching {
                        controller.install(fileUri).accept(
                            { ext ->
                                if (ext != null) bindExtensionActions(ext)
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

    private suspend fun applyThemeFile(file: File) {
        val res = themeManager.installThemeFromXpi(file)
        runCatching { file.delete() }
        withContext(Dispatchers.Main) {
            res.onSuccess { theme ->
                val note = if (theme.themeFrameImagePath == null && theme.effectiveFrameColor == null) {
                    "Theme applied (fallback colors; SVG-only theme)"
                } else {
                    "Theme applied: ${theme.name}"
                }
                _statusMessage.value = note
                onThemeApplied(theme)
                onToast(note)
            }.onFailure { err ->
                _statusMessage.value = "Theme install failed: ${err.message}"
                onToast("Theme install failed: ${err.message}")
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
                    defaultBrowserActions.remove(id)
                    defaultPageActions.remove(id)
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

    fun getPopupUrl(id: String): String {
        val ext = webExtensions[id] ?: return "moz-extension://$id/popup.html"
        return ext.metaData?.optionsPageUrl ?: "moz-extension://${ext.id}/popup.html"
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
        private const val TAG = "AgniExtensionManager"
        private const val BUILT_IN_AGENT_URI = "resource://android/assets/extensions/shriradhakrishna-devtools-agent/"
        private const val BUILT_IN_AGENT_ID = "shriradhakrishna-devtools-agent@shriradhakrishnasharnam.in"
        private const val LEGACY_BUILT_IN_AGENT_ID = "shri-devtools-agent@shriradhakrishnasharnam.in"
        const val NATIVE_APP_ID = "agni_devtools"
        private const val MAX_XPI_BYTES = 50L * 1024L * 1024L
    }
}
