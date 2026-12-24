/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Patterns
import android.webkit.URLUtil
import `in`.shriradhakrishnasharnam.anveshaka.agni.devtools.DevToolsBridgeServer
import `in`.shriradhakrishnasharnam.anveshaka.agni.extensions.ExtensionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.StorageController
import org.mozilla.geckoview.WebResponse
import java.net.URLEncoder
import java.util.UUID

class TabManager(
    private val context: Context,
    private val runtime: GeckoRuntime,
    private val store: BrowserStore,
    private val onSitePermissionPrompt: (SitePermissionPrompt) -> Unit,
    private val onToast: (String) -> Unit
) {
    private val sessions = mutableMapOf<String, GeckoSession>()
    private val _tabs = MutableStateFlow<List<BrowserTabState>>(emptyList())
    val tabs: StateFlow<List<BrowserTabState>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    private val _isDevToolsOpen = MutableStateFlow(false)
    val isDevToolsOpen: StateFlow<Boolean> = _isDevToolsOpen.asStateFlow()

    private val _devToolsDockMode = MutableStateFlow(DevToolsDockMode.BOTTOM)
    val devToolsDockMode: StateFlow<DevToolsDockMode> = _devToolsDockMode.asStateFlow()

    private var devToolsSession: GeckoSession? = null
    private var devToolsTargetTabId: String? = null

    lateinit var extensionManager: ExtensionManager
        private set
    lateinit var bridgeServer: DevToolsBridgeServer
        private set

    fun initializeBridges() {
        bridgeServer = DevToolsBridgeServer(
            context = context,
            tabListProvider = {
                _tabs.value.filterNot { it.isDevToolsTab }.map {
                    DevToolsBridgeServer.TabTarget(it.id, it.title, it.url)
                }
            },
            onCdpCommand = { channelId, tabId, msg ->
                val targetUrl = _tabs.value.firstOrNull { it.id == tabId }?.url.orEmpty()
                val outgoing = JSONObject()
                    .put("type", "cdp_command")
                    .put("channelId", channelId)
                    .put("tabUrl", targetUrl)
                    .put("id", msg.optInt("id", 0))
                    .put("method", msg.optString("method"))
                    .put("params", msg.optJSONObject("params") ?: JSONObject())
                extensionManager.sendToDevToolsAgent(outgoing)
            }
        )
        bridgeServer.start()

        extensionManager = ExtensionManager(
            context = context,
            runtime = runtime,
            onAgentMessage = { json -> handleAgentMessage(json) },
            onOpenUrlInTab = { url -> createTab(url, switchTo = true) }
        )
        extensionManager.installBuiltInDevToolsAgent()

        // Create initial home tab
        if (_tabs.value.isEmpty()) {
            createTab(BrowserTabState.ABOUT_HOME, switchTo = true)
        }
    }

    private fun handleAgentMessage(msg: JSONObject) {
        when (msg.optString("type")) {
            "cdp_response" -> {
                val channelId = msg.optString("channelId")
                val reply = JSONObject().put("id", msg.optInt("id", 0))
                if (msg.has("error") && !msg.isNull("error")) {
                    reply.put("error", msg.optJSONObject("error"))
                } else {
                    reply.put("result", msg.optJSONObject("result") ?: JSONObject())
                }
                bridgeServer.sendResponseToChannel(channelId, reply)
            }
            "cdp_event" -> {
                val tabUrl = msg.optString("tabUrl")
                val method = msg.optString("method")
                val params = msg.optJSONObject("params") ?: JSONObject()
                bridgeServer.broadcastCdpEvent(tabUrl, method, params)
            }
        }
    }

    fun getActiveTab(): BrowserTabState? =
        _tabs.value.firstOrNull { it.id == _activeTabId.value }

    fun getSession(tabId: String?): GeckoSession? = tabId?.let { sessions[it] }

    fun getDevToolsSession(): GeckoSession {
        return devToolsSession ?: GeckoSession(
            GeckoSessionSettings.Builder().usePrivateMode(false).build()
        ).also { session ->
            session.open(runtime)
            devToolsSession = session
        }
    }

    fun createTab(
        initialUrl: String = BrowserTabState.ABOUT_HOME,
        switchTo: Boolean = true,
        isDevToolsTab: Boolean = false
    ): String {
        val currentSettings = store.settings.value
        val id = UUID.randomUUID().toString()
        val desktop = !isDevToolsTab && currentSettings.globalDesktopMode
        val tabState = BrowserTabState(
            id = id,
            title = if (isDevToolsTab) "DevTools" else if (initialUrl == BrowserTabState.ABOUT_HOME) "New Tab" else initialUrl,
            url = initialUrl,
            isDesktopMode = desktop,
            isGrayscale = !isDevToolsTab && currentSettings.grayscaleMode,
            isReaderMode = !isDevToolsTab && currentSettings.readerModeDefault,
            zoomPercent = currentSettings.defaultZoomPercent,
            isSecure = initialUrl.startsWith("https://"),
            isDevToolsTab = isDevToolsTab
        )

        val sessionSettings = GeckoSessionSettings.Builder()
            .userAgentMode(
                if (desktop) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            )
            .build()
        val session = GeckoSession(sessionSettings)
        attachDelegates(id, session)
        session.open(runtime)
        sessions[id] = session

        _tabs.value = _tabs.value + tabState
        if (switchTo) {
            _activeTabId.value = id
        }
        if (initialUrl != BrowserTabState.ABOUT_HOME) {
            session.loadUri(initialUrl)
        }
        return id
    }

    fun switchToTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            _activeTabId.value = tabId
        }
    }

    fun closeTab(tabId: String) {
        val list = _tabs.value
        val index = list.indexOfFirst { it.id == tabId }
        if (index == -1) return
        sessions.remove(tabId)?.close()
        val remaining = list.filterNot { it.id == tabId }
        _tabs.value = remaining
        if (remaining.isEmpty()) {
            createTab(BrowserTabState.ABOUT_HOME, switchTo = true)
        } else if (_activeTabId.value == tabId) {
            val nextIdx = (index - 1).coerceAtLeast(0).coerceAtMost(remaining.lastIndex)
            _activeTabId.value = remaining[nextIdx].id
        }
        if (devToolsTargetTabId == tabId) {
            _isDevToolsOpen.value = false
            devToolsTargetTabId = null
        }
    }

    fun loadInput(input: String, tabId: String? = _activeTabId.value) {
        val targetId = tabId ?: return
        val session = sessions[targetId] ?: return
        val trimmed = input.trim()
        if (trimmed.isBlank()) return
        if (trimmed == BrowserTabState.ABOUT_HOME) {
            updateTab(targetId) { it.copy(url = BrowserTabState.ABOUT_HOME, title = "New Tab", isLoading = false, progress = 0) }
            return
        }
        val url = resolveUrlOrSearch(trimmed)
        updateTab(targetId) { it.copy(url = url, isSecure = url.startsWith("https://")) }
        session.loadUri(url)
    }

    fun resolveUrlOrSearch(input: String): String {
        val lower = input.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://") ||
            lower.startsWith("about:") || lower.startsWith("moz-extension://") ||
            lower.startsWith("file://")
        ) {
            return input
        }
        if (!input.contains(" ") && (Patterns.WEB_URL.matcher(input).matches() || input.startsWith("localhost"))) {
            return if (input.startsWith("localhost") || input.startsWith("127.0.0.1")) {
                "http://$input"
            } else {
                "https://$input"
            }
        }
        val s = store.settings.value
        val template = if (s.searchEngine == SearchEngine.CUSTOM) {
            s.customSearchUrl.ifBlank { SearchEngine.DUCKDUCKGO.queryUrlTemplate }
        } else {
            s.searchEngine.queryUrlTemplate
        }
        val encoded = URLEncoder.encode(input, "UTF-8")
        return if (template.contains("%s")) template.replace("%s", encoded) else "$template$encoded"
    }

    fun goBack(tabId: String? = _activeTabId.value) {
        tabId?.let { sessions[it]?.goBack() }
    }

    fun goForward(tabId: String? = _activeTabId.value) {
        tabId?.let { sessions[it]?.goForward() }
    }

    fun reload(tabId: String? = _activeTabId.value) {
        tabId?.let { sessions[it]?.reload() }
    }

    fun stop(tabId: String? = _activeTabId.value) {
        tabId?.let { sessions[it]?.stop() }
    }

    fun getBridgePortSafe(): Int = if (::bridgeServer.isInitialized) bridgeServer.port else 0

    fun refreshExtensionsSafe() {
        if (::extensionManager.isInitialized) {
            runCatching { extensionManager.refreshList() }
                .onFailure { onToast("Extensions unavailable: ${it.message}") }
        }
    }

    fun toggleDesktopMode(tabId: String? = _activeTabId.value) {
        val target = tabId ?: return
        val tab = _tabs.value.firstOrNull { it.id == target } ?: return
        val session = sessions[target] ?: return
        runCatching {
            val next = !tab.isDesktopMode
            session.settings.userAgentMode = if (next) {
                GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
            } else {
                GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            }
            updateTab(target) { it.copy(isDesktopMode = next) }
            if (tab.url != BrowserTabState.ABOUT_HOME) {
                session.reload()
            }
        }.onFailure { onToast("Desktop toggle failed: ${it.message}") }
    }

    fun toggleReaderMode(tabId: String? = _activeTabId.value) {
        val target = tabId ?: return
        val tab = _tabs.value.firstOrNull { it.id == target } ?: return
        if (!::extensionManager.isInitialized) return
        runCatching {
            val next = !tab.isReaderMode
            updateTab(target) { it.copy(isReaderMode = next) }
            extensionManager.sendToDevToolsAgent(
                JSONObject()
                    .put("type", "browser_action")
                    .put("action", "reader")
                    .put("tabUrl", tab.url)
                    .put("enabled", next)
            )
        }.onFailure { onToast("Reader mode failed: ${it.message}") }
    }

    fun toggleGrayscale(tabId: String? = _activeTabId.value) {
        val target = tabId ?: return
        val tab = _tabs.value.firstOrNull { it.id == target } ?: return
        runCatching {
            val next = !tab.isGrayscale
            updateTab(target) { it.copy(isGrayscale = next) }
            store.updateSettings { it.copy(grayscaleMode = next) }
            if (::extensionManager.isInitialized) {
                extensionManager.sendToDevToolsAgent(
                    JSONObject()
                        .put("type", "browser_action")
                        .put("action", "grayscale")
                        .put("tabUrl", tab.url)
                        .put("enabled", next)
                )
            }
        }.onFailure { onToast("Grayscale toggle failed: ${it.message}") }
    }

    fun adjustZoom(delta: Int, tabId: String? = _activeTabId.value) {
        val target = tabId ?: return
        val tab = _tabs.value.firstOrNull { it.id == target } ?: return
        val next = if (delta == 0) 100 else (tab.zoomPercent + delta).coerceIn(50, 225)
        updateTab(target) { it.copy(zoomPercent = next) }
        if (!::extensionManager.isInitialized) return
        runCatching {
            val scale = next / 100.0
            val expr = "document.documentElement.style.zoom = '$scale';"
            extensionManager.sendToDevToolsAgent(
                JSONObject()
                    .put("type", "cdp_command")
                    .put("channelId", "__zoom__")
                    .put("tabUrl", tab.url)
                    .put("id", 0)
                    .put("method", "Runtime.evaluate")
                    .put("params", JSONObject().put("expression", expr))
            )
        }
    }

    fun findInPage(query: String, forward: Boolean = true, tabId: String? = _activeTabId.value) {
        val session = tabId?.let { sessions[it] } ?: return
        runCatching {
            if (query.isBlank()) {
                session.finder.clear()
                return
            }
            val flags = if (forward) 0 else GeckoSession.FINDER_FIND_BACKWARDS
            session.finder.find(query, flags)
        }
    }

    fun clearFind(tabId: String? = _activeTabId.value) {
        runCatching { tabId?.let { sessions[it]?.finder?.clear() } }
    }

    fun openDevTools(isTablet: Boolean) {
        val active = getActiveTab() ?: return
        if (!::bridgeServer.isInitialized) {
            onToast("DevTools bridge is still starting")
            return
        }
        runCatching {
            val targetTabId = if (active.isDevToolsTab) devToolsTargetTabId ?: return else active.id
            devToolsTargetTabId = targetTabId
            val devToolsUrl = bridgeServer.buildDevToolsUrl(targetTabId)

            if (isTablet) {
                getDevToolsSession().loadUri(devToolsUrl)
                _isDevToolsOpen.value = true
            } else {
                val existing = _tabs.value.firstOrNull { it.isDevToolsTab }
                if (existing != null) {
                    switchToTab(existing.id)
                    sessions[existing.id]?.loadUri(devToolsUrl)
                } else {
                    createTab(devToolsUrl, switchTo = true, isDevToolsTab = true)
                }
            }
        }.onFailure { onToast("Could not open DevTools: ${it.message}") }
    }

    fun closeDevTools() {
        _isDevToolsOpen.value = false
    }

    fun toggleDevToolsDockMode() {
        _devToolsDockMode.value = if (_devToolsDockMode.value == DevToolsDockMode.BOTTOM) {
            DevToolsDockMode.SIDE
        } else {
            DevToolsDockMode.BOTTOM
        }
    }

    fun backFromDevToolsTab() {
        val target = devToolsTargetTabId
        if (target != null && _tabs.value.any { it.id == target }) {
            switchToTab(target)
        } else {
            _tabs.value.firstOrNull { !it.isDevToolsTab }?.let { switchToTab(it.id) }
        }
    }

    /**
     * 1-Tap Nuclear Session Purge: closes all tabs and clears cookies, cache,
     * history, DOM storage, and IndexedDB via GeckoView StorageController.
     */
    fun nuclearSessionPurge(doneMessage: String) {
        _isDevToolsOpen.value = false
        devToolsTargetTabId = null
        sessions.values.forEach { it.close() }
        sessions.clear()
        _tabs.value = emptyList()
        store.clearHistory()

        runtime.storageController.clearData(StorageController.ClearFlags.ALL).accept(
            {
                createTab(BrowserTabState.ABOUT_HOME, switchTo = true)
                onToast(doneMessage)
            },
            {
                createTab(BrowserTabState.ABOUT_HOME, switchTo = true)
                onToast(doneMessage)
            }
        )
    }

    fun shutdown() {
        devToolsSession?.close()
        devToolsSession = null
        sessions.values.forEach { it.close() }
        sessions.clear()
        if (::bridgeServer.isInitialized) bridgeServer.stop()
    }

    private fun attachDelegates(tabId: String, session: GeckoSession) {
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                val safeUrl = url.orEmpty()
                if (safeUrl.isNotBlank() && safeUrl != "about:blank") {
                    updateTab(tabId) {
                        it.copy(url = safeUrl, isSecure = safeUrl.startsWith("https://"))
                    }
                    val title = _tabs.value.firstOrNull { it.id == tabId }?.title ?: safeUrl
                    if (!safeUrl.startsWith("http://127.0.0.1")) {
                        store.recordHistory(title, safeUrl)
                    }
                }
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                updateTab(tabId) { it.copy(canGoBack = canGoBack) }
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                updateTab(tabId) { it.copy(canGoForward = canGoForward) }
            }
        }

        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                updateTab(tabId) { it.copy(isLoading = true, progress = 10) }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                updateTab(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                updateTab(tabId) { it.copy(isLoading = false, progress = if (success) 100 else 0) }
                val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
                if (tab.isGrayscale) {
                    extensionManager.sendToDevToolsAgent(
                        JSONObject().put("type", "browser_action").put("action", "grayscale").put("tabUrl", tab.url).put("enabled", true)
                    )
                }
                if (tab.isReaderMode) {
                    extensionManager.sendToDevToolsAgent(
                        JSONObject().put("type", "browser_action").put("action", "reader").put("tabUrl", tab.url).put("enabled", true)
                    )
                }
            }
        }

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                if (!title.isNullOrBlank()) {
                    updateTab(tabId) { it.copy(title = title) }
                }
            }

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                val url = response.uri
                if (url.endsWith(".xpi", ignoreCase = true) ||
                    response.headers["content-type"]?.contains("xpinstall", ignoreCase = true) == true
                ) {
                    extensionManager.installLocalXpiOrPrompt(url)
                    return
                }
                enqueueDownload(url, response.headers["content-type"] ?: "application/octet-stream")
            }
        }

        session.permissionDelegate = object : GeckoSession.PermissionDelegate {
            override fun onAndroidPermissionsRequest(
                session: GeckoSession,
                permissions: Array<out String>?,
                callback: GeckoSession.PermissionDelegate.Callback
            ) {
                callback.grant()
            }

            override fun onContentPermissionRequest(
                session: GeckoSession,
                perm: GeckoSession.PermissionDelegate.ContentPermission
            ): GeckoResult<Int> {
                val result = GeckoResult<Int>()
                val label = when (perm.permission) {
                    GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION -> "location"
                    GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION -> "notifications"
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE,
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE -> "autoplay"
                    else -> "generic"
                }
                onSitePermissionPrompt(
                    SitePermissionPrompt(
                        uri = perm.uri,
                        permissionType = label,
                        onAllow = { result.complete(GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW) },
                        onDeny = { result.complete(GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY) }
                    )
                )
                return result
            }

            override fun onMediaPermissionRequest(
                session: GeckoSession,
                uri: String,
                video: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                audio: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                callback: GeckoSession.PermissionDelegate.MediaCallback
            ) {
                val type = when {
                    !video.isNullOrEmpty() && !audio.isNullOrEmpty() -> "camera"
                    !video.isNullOrEmpty() -> "camera"
                    else -> "microphone"
                }
                onSitePermissionPrompt(
                    SitePermissionPrompt(
                        uri = uri,
                        permissionType = type,
                        onAllow = { callback.grant(video?.firstOrNull(), audio?.firstOrNull()) },
                        onDeny = { callback.reject() }
                    )
                )
            }
        }
    }

    private fun ExtensionManager.installLocalXpiOrPrompt(url: String) {
        onOpenUrlInTab("about:blank")
        runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val req = DownloadManager.Request(Uri.parse(url))
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            dm.enqueue(req)
        }
        onToast("Installing .xpi: $url")
        runtime.webExtensionController.install(url).accept(
            { refreshList() },
            { err -> onToast("Extension install failed: ${err?.message}") }
        )
    }

    private fun enqueueDownload(url: String, mimeType: String) {
        runCatching {
            val fileName = URLUtil.guessFileName(url, null, mimeType)
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(fileName)
                .setMimeType(mimeType)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            val downloadId = dm.enqueue(request)
            store.addDownload(
                DownloadItem(
                    id = downloadId,
                    fileName = fileName,
                    url = url,
                    mimeType = mimeType,
                    status = "Downloading"
                )
            )
            onToast("Downloading: $fileName")
        }.onFailure { err ->
            onToast("Download failed: ${err.message}")
        }
    }

    private fun updateTab(tabId: String, transform: (BrowserTabState) -> BrowserTabState) {
        _tabs.value = _tabs.value.map { if (it.id == tabId) transform(it) else it }
    }
}
