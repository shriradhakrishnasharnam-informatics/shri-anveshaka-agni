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
import android.os.Build
import android.os.Environment
import android.util.Patterns
import android.webkit.URLUtil
import `in`.shriradhakrishnasharnam.anveshaka.agni.crash.CrashLogger
import `in`.shriradhakrishnasharnam.anveshaka.agni.devtools.DevToolsBridgeServer
import `in`.shriradhakrishnasharnam.anveshaka.agni.extensions.ExtensionManager
import `in`.shriradhakrishnasharnam.anveshaka.agni.media.MediaSaver
import `in`.shriradhakrishnasharnam.anveshaka.agni.themes.AgniFirefoxTheme
import `in`.shriradhakrishnasharnam.anveshaka.agni.themes.FirefoxThemeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    private val themeManager: FirefoxThemeManager,
    private val onSitePermissionPrompt: (SitePermissionPrompt) -> Unit,
    private val onAndroidPermissionsRequest: (Array<String>, GeckoSession.PermissionDelegate.Callback) -> Unit,
    private val onContextMenu: (ContextMenuTarget) -> Unit,
    private val onThemeApplied: (AgniFirefoxTheme) -> Unit,
    private val onToast: (String) -> Unit
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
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

    @Volatile
    private var initialized = false

    @Volatile
    var safeModeEnabled: Boolean = false
        private set

    lateinit var extensionManager: ExtensionManager
        private set
    lateinit var bridgeServer: DevToolsBridgeServer
        private set

    fun initializeBridges(safeMode: Boolean = false) {
        if (initialized) return
        initialized = true
        safeModeEnabled = safeMode
        CrashLogger.isSafeModeActive = safeMode
        CrashLogger.lastAction = "initializeBridges(safeMode=$safeMode)"

        bridgeServer = DevToolsBridgeServer(
            context = context,
            tabListProvider = {
                _tabs.value.filterNot { it.isDevToolsTab }.map {
                    DevToolsBridgeServer.TabTarget(it.id, it.title, it.url)
                }
            },
            onCdpCommand = { channelId, tabId, msg ->
                if (!::extensionManager.isInitialized) return@DevToolsBridgeServer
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

        extensionManager = ExtensionManager(
            context = context,
            runtime = runtime,
            themeManager = themeManager,
            onAgentMessage = { json -> handleAgentMessage(json) },
            onOpenUrlInTab = { url -> createTab(url, switchTo = true) },
            onThemeApplied = { theme -> onThemeApplied(theme) },
            onToast = { msg -> onToast(msg) }
        )

        if (!safeMode) {
            bridgeServer.startAsync()
            runCatching { extensionManager.installBuiltInDevToolsAgent() }
                .onFailure { CrashLogger.recordNonFatal(context, "TabManager.initAgent", it) }
        }

        // Create initial home tab
        if (_tabs.value.isEmpty()) {
            createTab(BrowserTabState.ABOUT_HOME, switchTo = true)
        }
    }

    private fun handleAgentMessage(msg: JSONObject) {
        if (!::bridgeServer.isInitialized) return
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
            runCatching { session.open(runtime) }
                .onFailure { CrashLogger.recordNonFatal(context, "TabManager.devToolsOpen", it) }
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
        runCatching { session.open(runtime) }
            .onFailure { err ->
                CrashLogger.recordNonFatal(context, "TabManager.sessionOpen", err)
                onToast("Could not open browser tab: ${err.message}")
            }
        sessions[id] = session

        _tabs.value = _tabs.value + tabState
        if (switchTo) {
            _activeTabId.value = id
            CrashLogger.lastUrl = initialUrl
        }
        if (initialUrl != BrowserTabState.ABOUT_HOME) {
            runCatching { session.loadUri(initialUrl) }
                .onFailure { err -> CrashLogger.recordNonFatal(context, "TabManager.loadUri", err) }
        }
        return id
    }

    fun openInBackgroundTab(url: String) {
        if (url.isBlank()) return
        createTab(url, switchTo = false)
    }

    fun switchToTab(tabId: String) {
        val target = _tabs.value.firstOrNull { it.id == tabId } ?: return
        _activeTabId.value = tabId
        CrashLogger.lastUrl = target.url
    }

    fun closeTab(tabId: String) {
        val list = _tabs.value
        val index = list.indexOfFirst { it.id == tabId }
        if (index == -1) return
        runCatching { sessions.remove(tabId)?.close() }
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

    fun recoverCrashedTab(tabId: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        runCatching { sessions.remove(tabId)?.close() }
        val sessionSettings = GeckoSessionSettings.Builder()
            .userAgentMode(
                if (tab.isDesktopMode) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            )
            .build()
        val fresh = GeckoSession(sessionSettings)
        attachDelegates(tabId, fresh)
        runCatching { fresh.open(runtime) }
        sessions[tabId] = fresh
        updateTab(tabId) { it.copy(crashed = false, isLoading = tab.url != BrowserTabState.ABOUT_HOME, progress = 10) }
        if (tab.url != BrowserTabState.ABOUT_HOME) {
            runCatching { fresh.loadUri(tab.url) }
        }
    }

    fun loadInput(input: String, tabId: String? = _activeTabId.value) {
        val targetId = tabId ?: return
        val session = sessions[targetId] ?: return
        val trimmed = input.trim()
        if (trimmed.isBlank()) return
        if (trimmed == BrowserTabState.ABOUT_HOME) {
            CrashLogger.lastUrl = BrowserTabState.ABOUT_HOME
            updateTab(targetId) {
                it.copy(url = BrowserTabState.ABOUT_HOME, title = "New Tab", isLoading = false, progress = 0, crashed = false)
            }
            return
        }
        val url = resolveUrlOrSearch(trimmed)
        if (isXpiInstallUrl(url) && ::extensionManager.isInitialized) {
            extensionManager.installXpiFromUrlAsync(url)
            onToast("Inspecting .xpi package…")
            return
        }
        CrashLogger.lastAction = "loadInput"
        CrashLogger.lastUrl = url
        updateTab(targetId) { it.copy(url = url, isSecure = url.startsWith("https://"), crashed = false) }
        runCatching { session.loadUri(url) }
            .onFailure { err ->
                CrashLogger.recordNonFatal(context, "TabManager.loadInput", err)
                onToast("Could not load URL: ${err.message}")
            }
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
        tabId?.let { runCatching { sessions[it]?.goBack() } }
    }

    fun goForward(tabId: String? = _activeTabId.value) {
        tabId?.let { runCatching { sessions[it]?.goForward() } }
    }

    fun reload(tabId: String? = _activeTabId.value) {
        val target = tabId ?: return
        val tab = _tabs.value.firstOrNull { it.id == target }
        if (tab?.crashed == true) {
            recoverCrashedTab(target)
        } else {
            runCatching { sessions[target]?.reload() }
        }
    }

    fun stop(tabId: String? = _activeTabId.value) {
        tabId?.let { runCatching { sessions[it]?.stop() } }
    }

    fun getBridgePortSafe(): Int = if (::bridgeServer.isInitialized) bridgeServer.port else 0

    fun refreshExtensionsSafe() {
        if (::extensionManager.isInitialized) {
            runCatching { extensionManager.refreshList() }
                .onFailure { onToast("Extensions unavailable: ${it.message}") }
        }
    }

    fun saveMediaFromContextMenu(
        rawUrl: String,
        isImage: Boolean,
        pageUrl: String?,
        savedPrefix: String,
        failedPrefix: String
    ) {
        if (rawUrl.isBlank()) {
            onToast("$failedPrefix: Empty URL")
            return
        }
        if (rawUrl.startsWith("blob:", ignoreCase = true)) {
            if (!::extensionManager.isInitialized || safeModeEnabled) {
                onToast("$failedPrefix: Blob saving requires normal mode")
                return
            }
            extensionManager.extractBlobAsDataUrl(
                tabUrl = pageUrl.orEmpty(),
                blobUrl = rawUrl
            ) { ok, dataUrl, mimeType, error ->
                if (!ok || dataUrl.isNullOrBlank()) {
                    onToast("$failedPrefix: ${error ?: "cross-origin restricted"}")
                    return@extractBlobAsDataUrl
                }
                ioScope.launch {
                    val result = MediaSaver.saveFromUrlOrDataUri(
                        context = context,
                        rawUrl = dataUrl,
                        isImage = isImage,
                        mimeTypeHint = mimeType
                    )
                    withContext(Dispatchers.Main) {
                        result.onSuccess { saved ->
                            store.addDownload(
                                DownloadItem(
                                    id = System.currentTimeMillis(),
                                    fileName = saved.fileName,
                                    url = rawUrl.take(120),
                                    mimeType = saved.mimeType,
                                    status = "Saved"
                                )
                            )
                            onToast("$savedPrefix: ${saved.displayPath}")
                        }.onFailure { err ->
                            onToast("$failedPrefix: ${err.message}")
                        }
                    }
                }
            }
            return
        }

        ioScope.launch {
            val result = MediaSaver.saveFromUrlOrDataUri(
                context = context,
                rawUrl = rawUrl,
                isImage = isImage,
                referer = pageUrl
            )
            withContext(Dispatchers.Main) {
                result.onSuccess { saved ->
                    store.addDownload(
                        DownloadItem(
                            id = System.currentTimeMillis(),
                            fileName = saved.fileName,
                            url = if (rawUrl.startsWith("data:")) "data-uri" else rawUrl,
                            mimeType = saved.mimeType,
                            status = "Saved"
                        )
                    )
                    onToast("$savedPrefix: ${saved.displayPath}")
                }.onFailure { err ->
                    onToast("$failedPrefix: ${err.message}")
                }
            }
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
        if (safeModeEnabled) {
            onToast("DevTools bridge is disabled in Safe Mode")
            return
        }
        if (!::bridgeServer.isInitialized) {
            onToast("DevTools bridge is still starting")
            return
        }
        runCatching {
            val targetTabId = if (active.isDevToolsTab) devToolsTargetTabId ?: return else active.id
            devToolsTargetTabId = targetTabId
            val devToolsUrl = bridgeServer.buildDevToolsUrl(targetTabId)
            if (devToolsUrl == "about:blank") {
                onToast("DevTools bridge failed to bind local port")
                return
            }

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
        sessions.values.forEach { runCatching { it.close() } }
        sessions.clear()
        _tabs.value = emptyList()
        store.clearHistory()

        runCatching {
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
        }.onFailure {
            createTab(BrowserTabState.ABOUT_HOME, switchTo = true)
            onToast(doneMessage)
        }
    }

    fun shutdown() {
        runCatching { devToolsSession?.close() }
        devToolsSession = null
        sessions.values.forEach { runCatching { it.close() } }
        sessions.clear()
        if (::bridgeServer.isInitialized) runCatching { bridgeServer.stop() }
    }

    private fun isXpiInstallUrl(url: String): Boolean {
        val lower = url.lowercase()
        val path = lower.substringBefore('?').substringBefore('#')
        return path.endsWith(".xpi") ||
            (lower.contains("addons.mozilla.org/") && lower.contains("/downloads/"))
    }

    private fun attachDelegates(tabId: String, session: GeckoSession) {
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny> {
                val uri = request.uri.orEmpty()
                if (isXpiInstallUrl(uri) && ::extensionManager.isInitialized) {
                    extensionManager.installXpiFromUrlAsync(uri)
                    onToast("Inspecting .xpi package…")
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                return GeckoResult.fromValue(AllowOrDeny.ALLOW)
            }

            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                val safeUrl = url.orEmpty()
                if (safeUrl.isNotBlank() && safeUrl != "about:blank") {
                    if (tabId == _activeTabId.value) CrashLogger.lastUrl = safeUrl
                    updateTab(tabId) {
                        it.copy(url = safeUrl, isSecure = safeUrl.startsWith("https://"), crashed = false)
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
                updateTab(tabId) { it.copy(isLoading = true, progress = 10, crashed = false) }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                updateTab(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                updateTab(tabId) { it.copy(isLoading = false, progress = if (success) 100 else 0) }
                if (!::extensionManager.isInitialized) return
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

            override fun onCrash(session: GeckoSession) {
                CrashLogger.recordNonFatal(context, "GeckoSession.onCrash", RuntimeException("Content process crashed on tab $tabId"))
                updateTab(tabId) { it.copy(crashed = true, isLoading = false, progress = 0) }
                onToast("Tab recovered after content crash")
            }

            override fun onKill(session: GeckoSession) {
                CrashLogger.recordNonFatal(context, "GeckoSession.onKill", RuntimeException("Content process killed on tab $tabId"))
                updateTab(tabId) { it.copy(crashed = true, isLoading = false, progress = 0) }
            }

            override fun onContextMenu(
                session: GeckoSession,
                screenX: Int,
                screenY: Int,
                element: GeckoSession.ContentDelegate.ContextElement
            ) {
                val src = element.srcUri?.takeIf { it.isNotBlank() }
                val link = element.linkUri?.takeIf { it.isNotBlank() }
                val pageUrl = _tabs.value.firstOrNull { it.id == tabId }?.url
                val kind = when (element.type) {
                    GeckoSession.ContentDelegate.ContextElement.TYPE_IMAGE -> {
                        if (link != null) ContextMenuKind.IMAGE_AND_LINK else ContextMenuKind.IMAGE
                    }
                    GeckoSession.ContentDelegate.ContextElement.TYPE_VIDEO -> ContextMenuKind.VIDEO
                    GeckoSession.ContentDelegate.ContextElement.TYPE_AUDIO -> ContextMenuKind.AUDIO
                    else -> {
                        if (src != null && link != null) ContextMenuKind.IMAGE_AND_LINK
                        else if (src != null) ContextMenuKind.IMAGE
                        else if (link != null) ContextMenuKind.LINK
                        else return
                    }
                }
                onContextMenu(
                    ContextMenuTarget(
                        kind = kind,
                        srcUrl = src,
                        linkUrl = link,
                        title = element.title?.takeIf { it.isNotBlank() },
                        altText = element.altText?.takeIf { it.isNotBlank() },
                        pageUrl = pageUrl
                    )
                )
            }

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                val url = response.uri.orEmpty()
                if (url.isBlank()) return
                val contentType = response.headers.entries
                    .firstOrNull { it.key.equals("content-type", ignoreCase = true) }
                    ?.value
                    ?: "application/octet-stream"

                if (isXpiInstallUrl(url) || contentType.contains("xpinstall", ignoreCase = true)) {
                    if (::extensionManager.isInitialized) {
                        extensionManager.installXpiFromUrlAsync(url)
                        onToast("Inspecting .xpi package…")
                    }
                    return
                }
                if (url.startsWith("data:", ignoreCase = true) || url.startsWith("blob:", ignoreCase = true)) {
                    val isImg = contentType.startsWith("image/", ignoreCase = true) ||
                        url.startsWith("data:image/", ignoreCase = true)
                    saveMediaFromContextMenu(
                        rawUrl = url,
                        isImage = isImg,
                        pageUrl = _tabs.value.firstOrNull { it.id == tabId }?.url,
                        savedPrefix = "Saved",
                        failedPrefix = "Save failed"
                    )
                    return
                }
                enqueueDownload(url, contentType)
            }
        }

        session.permissionDelegate = object : GeckoSession.PermissionDelegate {
            override fun onAndroidPermissionsRequest(
                session: GeckoSession,
                permissions: Array<out String>?,
                callback: GeckoSession.PermissionDelegate.Callback
            ) {
                val nonNull = permissions?.filterNotNull().orEmpty()
                val list = Array(nonNull.size) { idx -> nonNull[idx] }
                if (list.isEmpty()) {
                    callback.grant()
                    return
                }
                runCatching {
                    onAndroidPermissionsRequest(list, callback)
                }.onFailure {
                    callback.reject()
                }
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

    private fun enqueueDownload(url: String, mimeType: String) {
        val safeMime = mimeType.substringBefore(';').trim().ifBlank { "application/octet-stream" }
        val guessed = runCatching { URLUtil.guessFileName(url, null, safeMime) }.getOrNull().orEmpty()
        val ext = MediaSaver.extensionForMime(safeMime, "bin")
        val fileName = MediaSaver.sanitizeFileName(guessed, ext)

        // Use MediaSaver on Android 10+ for clean Scoped Storage & failure resilience
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ioScope.launch {
                val dmOk = withContext(Dispatchers.Main) {
                    runCatching {
                        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                            ?: error("DownloadManager unavailable")
                        val request = DownloadManager.Request(Uri.parse(url))
                            .setTitle(fileName)
                            .setMimeType(safeMime)
                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                        val downloadId = dm.enqueue(request)
                        store.addDownload(
                            DownloadItem(
                                id = downloadId,
                                fileName = fileName,
                                url = url,
                                mimeType = safeMime,
                                status = "Downloading"
                            )
                        )
                        onToast("Downloading: $fileName")
                        true
                    }.getOrDefault(false)
                }
                if (!dmOk) {
                    val saved = MediaSaver.saveFromUrlOrDataUri(
                        context = context,
                        rawUrl = url,
                        isImage = safeMime.startsWith("image/", ignoreCase = true),
                        mimeTypeHint = safeMime
                    )
                    withContext(Dispatchers.Main) {
                        saved.onSuccess { res ->
                            store.addDownload(
                                DownloadItem(
                                    id = System.currentTimeMillis(),
                                    fileName = res.fileName,
                                    url = url,
                                    mimeType = res.mimeType,
                                    status = "Saved"
                                )
                            )
                            onToast("Saved: ${res.displayPath}")
                        }.onFailure { err ->
                            onToast("Download failed: ${err.message}")
                        }
                    }
                }
            }
            return
        }

        runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(fileName)
                .setMimeType(safeMime)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            val downloadId = dm.enqueue(request)
            store.addDownload(
                DownloadItem(
                    id = downloadId,
                    fileName = fileName,
                    url = url,
                    mimeType = safeMime,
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
