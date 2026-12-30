/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.util.Patterns
import android.webkit.URLUtil
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.BuildConfig
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.crash.CrashLogger
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.devtools.DevToolsState
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.devtools.ShriradhakrishnaDevToolsLocalServer
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.devtools.SourceAsset
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.extensions.ExtensionManager
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.media.MediaSaver
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.security.CertificateParser
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.security.SiteSecurityInfo
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.themes.AgniFirefoxTheme
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.themes.FirefoxThemeManager
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.vpn.VpnPrivacyManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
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
import java.net.URI
import java.net.URLEncoder
import java.util.UUID

class TabManager(
    private val context: Context,
    private val runtime: GeckoRuntime,
    private val store: BrowserStore,
    private val themeManager: FirefoxThemeManager,
    val vpnManager: VpnPrivacyManager,
    private val onSitePermissionPrompt: (SitePermissionPrompt) -> Unit,
    private val onAndroidPermissionsRequest: (Array<String>, GeckoSession.PermissionDelegate.Callback) -> Unit,
    private val onContextMenu: (ContextMenuTarget) -> Unit,
    private val onThemeApplied: (AgniFirefoxTheme) -> Unit,
    private val onToast: (String) -> Unit
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val sessions = mutableMapOf<String, GeckoSession>()
    private val navStates = mutableMapOf<String, TabNavState>()

    val devToolsState = DevToolsState()

    private val _tabs = MutableStateFlow<List<BrowserTabState>>(emptyList())
    val tabs: StateFlow<List<BrowserTabState>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    private val _isDevToolsOpen = MutableStateFlow(false)
    val isDevToolsOpen: StateFlow<Boolean> = _isDevToolsOpen.asStateFlow()

    private val _devToolsDockMode = MutableStateFlow(DevToolsDockMode.BOTTOM)
    val devToolsDockMode: StateFlow<DevToolsDockMode> = _devToolsDockMode.asStateFlow()

    private val _devToolsFrontendUrl = MutableStateFlow<String?>(null)
    val devToolsFrontendUrl: StateFlow<String?> = _devToolsFrontendUrl.asStateFlow()

    private val _devToolsReloadToken = MutableStateFlow(0L)
    val devToolsReloadToken: StateFlow<Long> = _devToolsReloadToken.asStateFlow()

    private val _readerArticle = MutableStateFlow<ReaderArticle?>(null)
    val readerArticle: StateFlow<ReaderArticle?> = _readerArticle.asStateFlow()

    private val _zoomHudPercent = MutableStateFlow<Int?>(null)
    val zoomHudPercent: StateFlow<Int?> = _zoomHudPercent.asStateFlow()

    private val _homeRefreshToken = MutableStateFlow(0L)
    val homeRefreshToken: StateFlow<Long> = _homeRefreshToken.asStateFlow()

    @Volatile
    private var devToolsServer: ShriradhakrishnaDevToolsLocalServer? = null

    @Volatile
    private var initialized = false

    @Volatile
    var safeModeEnabled: Boolean = false
        private set

    lateinit var extensionManager: ExtensionManager
        private set

    fun desktopFirefoxUserAgent(): String {
        val major = BuildConfig.GECKOVIEW_VERSION.substringBefore('.').toIntOrNull() ?: 162
        return "Mozilla/5.0 (X11; Linux x86_64; rv:$major.0) Gecko/20100101 Firefox/$major.0"
    }

    fun initializeBridges(safeMode: Boolean = false) {
        if (initialized) return
        initialized = true
        safeModeEnabled = safeMode
        CrashLogger.isSafeModeActive = safeMode
        CrashLogger.lastAction = "initializeBridges(safeMode=$safeMode)"

        extensionManager = ExtensionManager(
            context = context,
            runtime = runtime,
            themeManager = themeManager,
            onAgentMessage = { type, _, payload -> handleAgentEvent(type, payload) },
            onOpenUrlInTab = { url -> createTab(url, switchTo = true) },
            onThemeApplied = { theme -> onThemeApplied(theme) },
            onToast = { msg -> onToast(msg) }
        )

        if (!safeMode) {
            runCatching {
                extensionManager.installBuiltInDevToolsAgent {
                    pushProxyConfigToExtension()
                    refreshDevToolsAll()
                }
            }.onFailure { CrashLogger.recordNonFatal(context, "TabManager.initAgent", it) }
        }

        if (_tabs.value.isEmpty()) {
            val startUrl = store.settings.value.homepageUrl.ifBlank { BrowserTabState.ABOUT_HOME }
            createTab(startUrl, switchTo = true)
        }
    }

    private fun ensureDevToolsServerStarted() {
        ioScope.launch {
            val server = devToolsServer ?: ShriradhakrishnaDevToolsLocalServer(
                context = context,
                assetRoot = "devtools",
                onCdpFromFrontend = { rawJson ->
                    val tabUrl = getActiveTab()?.url.orEmpty()
                    if (::extensionManager.isInitialized && tabUrl.startsWith("http")) {
                        mainScope.launch {
                            extensionManager.sendCommand(
                                "cdp_in",
                                JSONObject()
                                    .put("message", rawJson)
                                    .put("tabUrl", tabUrl)
                            )
                        }
                    }
                }
            ).also { devToolsServer = it }

            runCatching {
                val url = server.buildFrontendUrl()
                _devToolsFrontendUrl.value = url
            }.onFailure { err ->
                CrashLogger.recordNonFatal(context, "TabManager.devToolsServer", err)
            }
        }
    }

    private fun handleAgentEvent(type: String, payload: JSONObject) {
        if (type == "cdp_out") {
            val raw = payload.optString("message")
            val srv = devToolsServer
            if (raw.isNotBlank() && srv != null) {
                ioScope.launch { srv.sendCdpToFrontend(raw) }
            }
            return
        }

        mainScope.launch {
            when (type) {
                "agent_ready" -> {
                    devToolsState.setBridgeConnected(true)
                    pushProxyConfigToExtension()
                }
                "cdp_ready" -> {
                    devToolsState.setBridgeConnected(true)
                    if (_isDevToolsOpen.value) {
                        _devToolsReloadToken.value = System.currentTimeMillis()
                    }
                }
                "console_event" -> {
                    devToolsState.addConsoleEntry(
                        level = payload.optString("level", "log"),
                        text = payload.optString("text"),
                        timestamp = payload.optLong("timestamp", System.currentTimeMillis())
                    )
                }
                "network_event" -> devToolsState.upsertNetworkEvent(payload)
                "picker_selected" -> {
                    devToolsState.setPickerActive(false)
                    val nodeId = payload.optInt("nodeId", 0)
                    if (nodeId > 0) loadDomStyles(nodeId)
                }
            }
        }
    }

    fun pushProxyConfigToExtension() {
        if (!::extensionManager.isInitialized) return
        ioScope.launch {
            if (store.settings.value.vpnMode == VpnMode.FREE_ORBOT_DOH && store.settings.value.vpnEnabled) {
                vpnManager.probeOrbotPort()
            }
            val cfg = vpnManager.buildExtensionProxyPayload(store.settings.value, store.vpnSiteRules.value)
            withContext(Dispatchers.Main) {
                extensionManager.sendCommand("set_proxy_config", cfg)
            }
        }
    }

    fun getActiveTab(): BrowserTabState? =
        _tabs.value.firstOrNull { it.id == _activeTabId.value }

    fun getSession(tabId: String?): GeckoSession? = tabId?.let { sessions[it] }

    private fun syncActiveTabToExtensions() {
        if (::extensionManager.isInitialized) {
            extensionManager.setActiveTabSession(sessions[_activeTabId.value], sessions.values)
        }
    }

    private fun buildSessionSettings(desktop: Boolean): GeckoSessionSettings {
        val b = GeckoSessionSettings.Builder()
            .userAgentMode(
                if (desktop) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            )
            .viewportMode(
                if (desktop) GeckoSessionSettings.VIEWPORT_MODE_DESKTOP
                else GeckoSessionSettings.VIEWPORT_MODE_MOBILE
            )
        if (desktop) {
            b.userAgentOverride(desktopFirefoxUserAgent())
        }
        return b.build()
    }

    private fun applyUaPolicyForUrl(session: GeckoSession, url: String, tabDesktop: Boolean) {
        val isAmo = url.contains("addons.mozilla.org", ignoreCase = true)
        val useDesktop = isAmo || tabDesktop || store.settings.value.globalDesktopMode
        runCatching {
            session.settings.userAgentMode = if (useDesktop) {
                GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
            } else {
                GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            }
            session.settings.viewportMode = if (useDesktop) {
                GeckoSessionSettings.VIEWPORT_MODE_DESKTOP
            } else {
                GeckoSessionSettings.VIEWPORT_MODE_MOBILE
            }
            session.settings.userAgentOverride = if (useDesktop) desktopFirefoxUserAgent() else null
        }
    }

    private fun rewriteAmoDesktopUrl(rawUrl: String): String {
        val lower = rawUrl.lowercase()
        if (!lower.contains("addons.mozilla.org/")) return rawUrl
        val isDesktopGlobal = store.settings.value.globalDesktopMode
        return when {
            lower.contains("/android/themes") -> rawUrl.replace(Regex("/android/themes", RegexOption.IGNORE_CASE), "/firefox/themes")
            isDesktopGlobal && lower.contains("/android/extensions") -> rawUrl.replace(Regex("/android/extensions", RegexOption.IGNORE_CASE), "/firefox/extensions")
            isDesktopGlobal && lower.contains("/android/addon/") -> rawUrl.replace(Regex("/android/addon/", RegexOption.IGNORE_CASE), "/firefox/addon/")
            else -> rawUrl
        }
    }

    fun createTab(
        initialUrl: String = BrowserTabState.ABOUT_HOME,
        switchTo: Boolean = true,
        isDevToolsTab: Boolean = false
    ): String {
        val currentSettings = store.settings.value
        val rewrittenUrl = if (initialUrl == BrowserTabState.ABOUT_HOME) initialUrl else rewriteAmoDesktopUrl(initialUrl)
        val id = UUID.randomUUID().toString()
        val desktop = !isDevToolsTab && (currentSettings.globalDesktopMode || rewrittenUrl.contains("addons.mozilla.org", true))
        val host = hostOf(rewrittenUrl)
        val initialZoom = if (host.isNotBlank()) store.getDomainZoom(host) else currentSettings.defaultZoomPercent

        val tabState = BrowserTabState(
            id = id,
            title = if (rewrittenUrl == BrowserTabState.ABOUT_HOME) "New Tab" else rewrittenUrl,
            url = rewrittenUrl,
            isDesktopMode = desktop,
            isGrayscale = !isDevToolsTab && currentSettings.grayscaleMode,
            isReaderMode = false,
            zoomPercent = initialZoom,
            isSecure = rewrittenUrl.startsWith("https://"),
            isDevToolsTab = isDevToolsTab
        )

        val session = GeckoSession(buildSessionSettings(desktop))
        attachDelegates(id, session)
        runCatching { session.open(runtime) }
            .onFailure { err ->
                CrashLogger.recordNonFatal(context, "TabManager.sessionOpen", err)
                onToast("Could not open browser tab: ${err.message}")
            }
        if (::extensionManager.isInitialized) {
            extensionManager.attachSessionDelegate(session)
        }
        val isHome = DeveloperGate.isHomeUrl(rewrittenUrl)
        navStates[id] = TabNavState(
            currentUrl = if (isHome) BrowserTabState.ABOUT_HOME else rewrittenUrl,
            isShowingHome = isHome,
            canReturnToHome = !isHome
        )
        sessions[id] = session

        _tabs.value = _tabs.value + tabState
        if (switchTo) {
            _activeTabId.value = id
            _readerArticle.value = null
            CrashLogger.lastUrl = rewrittenUrl
            syncActiveTabToExtensions()
        }
        if (!isHome && !DeveloperGate.isInternalUrl(rewrittenUrl)) {
            applyUaPolicyForUrl(session, rewrittenUrl, desktop)
            runCatching { session.loadUri(rewrittenUrl) }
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
        _readerArticle.value = null
        CrashLogger.lastUrl = target.url
        syncActiveTabToExtensions()
        if (_isDevToolsOpen.value && target.url.startsWith("http")) {
            _devToolsReloadToken.value = System.currentTimeMillis()
        }
    }

    fun closeTab(tabId: String) {
        val list = _tabs.value
        val index = list.indexOfFirst { it.id == tabId }
        if (index == -1) return
        val removed = sessions.remove(tabId)
        navStates.remove(tabId)
        if (removed != null) {
            if (::extensionManager.isInitialized) extensionManager.detachSessionDelegate(removed)
            runCatching { removed.close() }
        }
        val remaining = list.filterNot { it.id == tabId }
        _tabs.value = remaining
        if (remaining.isEmpty()) {
            createTab(BrowserTabState.ABOUT_HOME, switchTo = true)
        } else if (_activeTabId.value == tabId) {
            val nextIdx = (index - 1).coerceAtLeast(0).coerceAtMost(remaining.lastIndex)
            _activeTabId.value = remaining[nextIdx].id
            _readerArticle.value = null
            syncActiveTabToExtensions()
        }
    }

    fun recoverCrashedTab(tabId: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        val old = sessions.remove(tabId)
        if (old != null && ::extensionManager.isInitialized) extensionManager.detachSessionDelegate(old)
        runCatching { old?.close() }
        val fresh = GeckoSession(buildSessionSettings(tab.isDesktopMode))
        attachDelegates(tabId, fresh)
        runCatching { fresh.open(runtime) }
        if (::extensionManager.isInitialized) extensionManager.attachSessionDelegate(fresh)
        sessions[tabId] = fresh
        if (tabId == _activeTabId.value) {
            syncActiveTabToExtensions()
        }
        updateTab(tabId) { it.copy(crashed = false, isLoading = tab.url != BrowserTabState.ABOUT_HOME, progress = 10) }
        if (tab.url != BrowserTabState.ABOUT_HOME && !DeveloperGate.isInternalUrl(tab.url)) {
            applyUaPolicyForUrl(fresh, tab.url, tab.isDesktopMode)
            runCatching { fresh.loadUri(tab.url) }
        }
    }

    private fun syncNavFlagsToTab(tabId: String, state: TabNavState) {
        updateTab(tabId) {
            it.copy(
                canGoBack = state.effectiveCanGoBack,
                canGoForward = state.effectiveCanGoForward,
                isReaderMode = state.isReaderMode
            )
        }
    }

    fun loadInput(input: String, tabId: String? = _activeTabId.value) {
        val targetId = tabId ?: return
        val session = sessions[targetId] ?: return
        val trimmed = input.trim()
        if (trimmed.isBlank()) return
        if (DeveloperGate.isHomeUrl(trimmed)) {
            CrashLogger.lastUrl = BrowserTabState.ABOUT_HOME
            _readerArticle.value = null
            val nextNav = NavigationHistoryController.onNavigateToUrl(
                navStates[targetId] ?: TabNavState(),
                BrowserTabState.ABOUT_HOME
            )
            navStates[targetId] = nextNav
            updateTab(targetId) {
                it.copy(
                    url = BrowserTabState.ABOUT_HOME,
                    title = "New Tab",
                    isLoading = false,
                    progress = 0,
                    crashed = false,
                    isReaderMode = false,
                    isSecure = false,
                    siteSecurity = null,
                    canGoBack = nextNav.effectiveCanGoBack,
                    canGoForward = nextNav.effectiveCanGoForward
                )
            }
            return
        }
        // Strict OFF-by-default Developer Settings gate for agni:// and about:config/support/networking/memory
        if (DeveloperGate.isInternalUrl(trimmed)) {
            if (!DeveloperGate.canAccessInternalUrl(store.settings.value, trimmed)) {
                onToast("Developer URLs are locked. Enable Settings → Advanced → Developer Settings first.")
                return
            }
            val canonical = "agni://${DeveloperGate.canonicalInternalRoute(trimmed)}"
            val nextNav = NavigationHistoryController.onNavigateToUrl(
                navStates[targetId] ?: TabNavState(),
                canonical
            )
            navStates[targetId] = nextNav
            _readerArticle.value = null
            updateTab(targetId) {
                it.copy(
                    url = canonical,
                    title = canonical,
                    isLoading = false,
                    progress = 100,
                    crashed = false,
                    isReaderMode = false,
                    isSecure = false,
                    siteSecurity = null,
                    canGoBack = nextNav.effectiveCanGoBack,
                    canGoForward = nextNav.effectiveCanGoForward
                )
            }
            return
        }
        val url = rewriteAmoDesktopUrl(resolveUrlOrSearch(trimmed))
        if (isXpiInstallUrl(url) && ::extensionManager.isInitialized) {
            if (!DeveloperGate.canInstallLocalXpi(store.settings.value)) {
                onToast("Local .xpi installation is off. Enable Settings → Advanced → Developer Settings → Allow local .xpi installation.")
                return
            }
            extensionManager.installXpiFromUrlAsync(url)
            onToast("Inspecting .xpi package…")
            return
        }
        CrashLogger.lastAction = "loadInput"
        CrashLogger.lastUrl = url
        _readerArticle.value = null
        val nextNav = NavigationHistoryController.onNavigateToUrl(
            navStates[targetId] ?: TabNavState(),
            url
        )
        navStates[targetId] = nextNav
        val tab = _tabs.value.firstOrNull { it.id == targetId }
        applyUaPolicyForUrl(session, url, tab?.isDesktopMode == true)
        updateTab(targetId) {
            it.copy(
                url = url,
                isSecure = url.startsWith("https://"),
                siteSecurity = null,
                crashed = false,
                isReaderMode = false,
                canGoBack = nextNav.effectiveCanGoBack,
                canGoForward = nextNav.effectiveCanGoForward
            )
        }
        runCatching { session.loadUri(url) }
            .onFailure { err ->
                CrashLogger.recordNonFatal(context, "TabManager.loadInput", err)
                onToast("Could not load URL: ${err.message}")
            }
    }

    fun resolveUrlOrSearch(input: String): String {
        val lower = input.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://") ||
            lower.startsWith("about:") || lower.startsWith("agni://") ||
            lower.startsWith("moz-extension://") || lower.startsWith("file://")
        ) return input
        if (!input.contains(" ") && (Patterns.WEB_URL.matcher(input).matches() || input.startsWith("localhost"))) {
            return if (input.startsWith("localhost") || input.startsWith("127.0.0.1")) "http://$input" else "https://$input"
        }
        val s = store.settings.value
        val template = if (s.searchEngine == SearchEngine.CUSTOM) {
            s.customSearchUrl.ifBlank { SearchEngine.DUCKDUCKGO.queryUrlTemplate }
        } else s.searchEngine.queryUrlTemplate
        val encoded = URLEncoder.encode(input, "UTF-8")
        return if (template.contains("%s")) template.replace("%s", encoded) else "$template$encoded"
    }

    fun goBack(tabId: String? = _activeTabId.value) {
        val target = tabId ?: return
        val curState = (navStates[target] ?: TabNavState()).copy(isReaderMode = _readerArticle.value != null)
        val (nextState, action) = NavigationHistoryController.resolveBack(curState)
        navStates[target] = nextState
        when (action) {
            NavAction.ExitReaderMode -> exitReaderMode()
            NavAction.GoBackSession -> {
                runCatching { sessions[target]?.goBack() }
                syncNavFlagsToTab(target, nextState)
            }
            is NavAction.ShowHome -> {
                _readerArticle.value = null
                CrashLogger.lastUrl = BrowserTabState.ABOUT_HOME
                updateTab(target) {
                    it.copy(
                        url = BrowserTabState.ABOUT_HOME,
                        title = "New Tab",
                        isLoading = false,
                        progress = 0,
                        isReaderMode = false,
                        crashed = false,
                        canGoBack = nextState.effectiveCanGoBack,
                        canGoForward = nextState.effectiveCanGoForward
                    )
                }
            }
            else -> syncNavFlagsToTab(target, nextState)
        }
    }

    fun goForward(tabId: String? = _activeTabId.value) {
        val target = tabId ?: return
        val curState = navStates[target] ?: TabNavState()
        val (nextState, action) = NavigationHistoryController.resolveForward(curState)
        navStates[target] = nextState
        when (action) {
            is NavAction.ResumeSession -> {
                CrashLogger.lastUrl = action.url
                updateTab(target) {
                    it.copy(
                        url = action.url,
                        isSecure = action.url.startsWith("https://"),
                        isLoading = false,
                        crashed = false,
                        canGoBack = nextState.effectiveCanGoBack,
                        canGoForward = nextState.effectiveCanGoForward
                    )
                }
            }
            NavAction.GoForwardSession -> {
                runCatching { sessions[target]?.goForward() }
                syncNavFlagsToTab(target, nextState)
            }
            else -> syncNavFlagsToTab(target, nextState)
        }
    }

    fun reload(tabId: String? = _activeTabId.value) {
        val target = tabId ?: return
        val tab = _tabs.value.firstOrNull { it.id == target }
        val curState = (navStates[target] ?: TabNavState(
            currentUrl = tab?.url ?: BrowserTabState.ABOUT_HOME,
            isShowingHome = tab == null || DeveloperGate.isHomeUrl(tab.url),
            isCrashed = tab?.crashed == true
        ))
        when (NavigationHistoryController.resolveRefresh(curState)) {
            NavAction.RefreshHome -> _homeRefreshToken.value = System.currentTimeMillis()
            NavAction.RecoverCrashed -> recoverCrashedTab(target)
            NavAction.ReloadSession -> {
                // Strictly reload the active session — NEVER loadUri(omniboxText)!
                if (tab != null && !DeveloperGate.isInternalUrl(tab.url)) {
                    runCatching { sessions[target]?.reload() }
                }
            }
            else -> {}
        }
    }

    fun stop(tabId: String? = _activeTabId.value) {
        tabId?.let { runCatching { sessions[it]?.stop() } }
    }

    fun clearSiteDataForHost(host: String) {
        val clean = host.trim()
        if (clean.isBlank()) return
        runCatching {
            runtime.storageController.clearDataFromHost(clean, StorageController.ClearFlags.ALL).accept(
                { onToast("Cleared cookies & site data for $clean") },
                { err -> onToast("Clear failed: ${err?.message ?: "error"}") }
            )
        }.onFailure { err -> onToast("Clear failed: ${err.message}") }
    }

    fun refreshExtensionsSafe() {
        if (::extensionManager.isInitialized) {
            runCatching { extensionManager.refreshList() }
                .onFailure { onToast("Extensions unavailable: ${it.message}") }
        }
    }

    fun openExtensionPopup(extensionId: String) {
        if (::extensionManager.isInitialized) {
            extensionManager.openExtensionAction(extensionId, getSession(_activeTabId.value))
        }
    }

    fun toggleDesktopMode(tabId: String? = _activeTabId.value) {
        val target = tabId ?: return
        val tab = _tabs.value.firstOrNull { it.id == target } ?: return
        val session = sessions[target] ?: return
        runCatching {
            val next = !tab.isDesktopMode
            updateTab(target) { it.copy(isDesktopMode = next) }
            applyUaPolicyForUrl(session, tab.url, next)
            if (tab.url != BrowserTabState.ABOUT_HOME) {
                session.reload()
            }
        }.onFailure { onToast("Desktop toggle failed: ${it.message}") }
    }

    // ---------- Real Zoom (50%–300% + Per-Domain Persist + HUD) ----------
    fun adjustZoom(delta: Int, tabId: String? = _activeTabId.value) {
        val target = tabId ?: return
        val tab = _tabs.value.firstOrNull { it.id == target } ?: return
        val next = if (delta == 0) 100 else (tab.zoomPercent + delta).coerceIn(50, 300)
        updateTab(target) { it.copy(zoomPercent = next) }
        val host = hostOf(tab.url)
        if (host.isNotBlank()) store.setDomainZoom(host, next)
        applyZoomToPage(tab.url, next)
        _zoomHudPercent.value = next
        mainScope.launch {
            delay(1600)
            if (_zoomHudPercent.value == next) _zoomHudPercent.value = null
        }
    }

    private fun applyZoomToPage(tabUrl: String, zoomPercent: Int) {
        if (!::extensionManager.isInitialized || tabUrl == BrowserTabState.ABOUT_HOME) return
        val payload = JSONObject()
            .put("tabUrl", tabUrl)
            .put("factor", zoomPercent / 100.0)
            .put("forceZoom", store.settings.value.forceEnableZoom)
        extensionManager.sendCommand("set_zoom", payload)
    }

    // ---------- Real Offline Reader Mode (Readability.js) ----------
    fun toggleReaderMode(tabId: String? = _activeTabId.value) {
        val target = tabId ?: return
        if (_readerArticle.value != null) {
            exitReaderMode()
            return
        }
        val tab = _tabs.value.firstOrNull { it.id == target } ?: return
        if (tab.url == BrowserTabState.ABOUT_HOME || tab.url.startsWith("about:") || tab.url.startsWith("moz-extension:")) {
            onToast("Reader Mode is only available on web articles")
            return
        }
        if (!::extensionManager.isInitialized || safeModeEnabled) {
            onToast("Reader Mode requires normal mode")
            return
        }
        extensionManager.sendCommand(
            "extract_reader",
            JSONObject().put("tabUrl", tab.url)
        ) { res ->
            mainScope.launch {
                if (res.optBoolean("ok", false)) {
                    _readerArticle.value = ReaderArticle(
                        title = res.optString("title", tab.title),
                        byline = res.optString("byline"),
                        siteName = res.optString("siteName"),
                        excerpt = res.optString("excerpt"),
                        readingTimeMinutes = res.optInt("readingTimeMinutes", 1),
                        contentHtml = res.optString("contentHtml"),
                        textContent = res.optString("textContent"),
                        sourceUrl = tab.url
                    )
                    updateTab(target) { it.copy(isReaderMode = true) }
                } else {
                    onToast(res.optString("error", "This page does not look like an article."))
                }
            }
        }
    }

    fun exitReaderMode() {
        _readerArticle.value = null
        _activeTabId.value?.let { id -> updateTab(id) { it.copy(isReaderMode = false) } }
    }

    // ---------- Dual-Layer High-Contrast Grayscale ----------
    fun toggleGrayscale(tabId: String? = _activeTabId.value) {
        val next = !store.settings.value.grayscaleMode
        store.updateSettings { it.copy(grayscaleMode = next) }
        _tabs.value = _tabs.value.map { it.copy(isGrayscale = next) }
        applyGrayscaleToActivePages(next)
    }

    fun applyGrayscaleToActivePages(enabled: Boolean = store.settings.value.grayscaleMode) {
        if (!::extensionManager.isInitialized) return
        val eInk = store.settings.value.eInkContrastMode
        _tabs.value.filter { it.url != BrowserTabState.ABOUT_HOME }.forEach { tab ->
            extensionManager.sendCommand(
                "set_grayscale",
                JSONObject().put("tabUrl", tab.url).put("enabled", enabled).put("eInkMode", eInk)
            )
        }
    }

    // ---------- On-Device Desktop DevTools + Native Lite Actions ----------
    fun openDevTools() {
        if (safeModeEnabled) {
            onToast("Shriradhakrishna DevTools is disabled in Safe Mode")
            return
        }
        if (!DeveloperGate.canShowDevToolsMenu(store.settings.value)) {
            onToast("Enable Settings → Advanced → Developer Settings → On-Device Shriradhakrishna DevTools first.")
            return
        }
        ensureDevToolsServerStarted()
        _isDevToolsOpen.value = true
        _devToolsReloadToken.value = System.currentTimeMillis()
        refreshDevToolsAll()
    }

    fun closeDevTools() {
        _isDevToolsOpen.value = false
        if (::extensionManager.isInitialized) {
            extensionManager.sendCommand("dom_inspect_stop", JSONObject().put("tabUrl", getActiveTab()?.url.orEmpty()))
        }
        devToolsState.setPickerActive(false)
    }

    fun setDevToolsDockMode(mode: DevToolsDockMode) {
        _devToolsDockMode.value = mode
    }

    fun cycleDevToolsDockMode() {
        _devToolsDockMode.value = when (_devToolsDockMode.value) {
            DevToolsDockMode.BOTTOM -> DevToolsDockMode.SIDE
            DevToolsDockMode.SIDE -> DevToolsDockMode.FULL_SHEET
            DevToolsDockMode.FULL_SHEET -> DevToolsDockMode.BOTTOM
        }
    }

    fun reloadDesktopDevTools() {
        ensureDevToolsServerStarted()
        _devToolsReloadToken.value = System.currentTimeMillis()
    }

    fun refreshDevToolsAll() {
        val tabUrl = getActiveTab()?.url.orEmpty()
        if (!::extensionManager.isInitialized) return
        extensionManager.sendCommand("console_history", JSONObject().put("tabUrl", tabUrl)) { res ->
            mainScope.launch { devToolsState.loadConsoleHistory(res.optJSONArray("entries")) }
        }
        extensionManager.sendCommand("network_list", JSONObject().put("tabUrl", tabUrl)) { res ->
            mainScope.launch { devToolsState.setNetworkList(res.optJSONArray("entries")) }
        }
        refreshDomTree()
        refreshSources()
        refreshStorage()
    }

    fun evalConsoleExpression(expr: String) {
        val trimmed = expr.trim()
        if (trimmed.isBlank()) return
        devToolsState.addConsoleEntry("input", "> $trimmed")
        devToolsState.recordCommandHistory(trimmed)
        val tab = getActiveTab()
        val tabUrl = tab?.url.orEmpty()
        if (tab == null || tabUrl == BrowserTabState.ABOUT_HOME || tabUrl.startsWith("about:") || tabUrl.startsWith("moz-extension:")) {
            devToolsState.addConsoleEntry("error", "Cannot evaluate JS on privileged page ($tabUrl). Open an http/https webpage first.")
            return
        }
        if (!::extensionManager.isInitialized || !extensionManager.agentReady.value) {
            devToolsState.addConsoleEntry("error", "DevTools extension port disconnected. Reload the page or restart normal mode.")
            return
        }
        extensionManager.sendCommand(
            "eval",
            JSONObject().put("tabUrl", tabUrl).put("expression", trimmed)
        ) { res ->
            mainScope.launch {
                if (res.optBoolean("clearConsole", false)) {
                    devToolsState.clearConsole()
                } else if (!res.optBoolean("ok", false)) {
                    devToolsState.addConsoleEntry("error", res.optString("error", "Evaluation unavailable"))
                } else {
                    val lvl = if (res.optBoolean("isError", false)) "error" else "result"
                    devToolsState.addConsoleEntry(lvl, res.optString("value", "undefined"))
                }
            }
        }
    }

    fun refreshDomTree() {
        val tabUrl = getActiveTab()?.url.orEmpty()
        if (!::extensionManager.isInitialized || tabUrl == BrowserTabState.ABOUT_HOME) return
        extensionManager.sendCommand("dom_tree", JSONObject().put("tabUrl", tabUrl)) { res ->
            mainScope.launch {
                if (res.optBoolean("ok", false)) devToolsState.setDomRoot(res.optJSONObject("root"))
            }
        }
    }

    fun loadDomChildren(nodeId: Int) {
        val tabUrl = getActiveTab()?.url.orEmpty()
        extensionManager.sendCommand(
            "dom_children",
            JSONObject().put("tabUrl", tabUrl).put("nodeId", nodeId)
        ) { res ->
            mainScope.launch {
                if (res.optBoolean("ok", false)) devToolsState.mergeDomChildren(nodeId, res.optJSONArray("children"))
            }
        }
    }

    fun loadDomStyles(nodeId: Int) {
        val tabUrl = getActiveTab()?.url.orEmpty()
        extensionManager.sendCommand(
            "dom_styles",
            JSONObject().put("tabUrl", tabUrl).put("nodeId", nodeId)
        ) { res ->
            mainScope.launch { devToolsState.setStyleInfo(res) }
        }
    }

    fun toggleDomPicker() {
        val next = !devToolsState.pickerActive.value
        devToolsState.setPickerActive(next)
        val tabUrl = getActiveTab()?.url.orEmpty()
        extensionManager.sendCommand(
            if (next) "dom_inspect_start" else "dom_inspect_stop",
            JSONObject().put("tabUrl", tabUrl)
        )
    }

    fun editDomStyle(nodeId: Int, cssText: String) {
        val tabUrl = getActiveTab()?.url.orEmpty()
        extensionManager.sendCommand(
            "dom_edit_style",
            JSONObject().put("tabUrl", tabUrl).put("nodeId", nodeId).put("cssText", cssText)
        ) { loadDomStyles(nodeId) }
    }

    fun editDomText(nodeId: Int, text: String) {
        val tabUrl = getActiveTab()?.url.orEmpty()
        extensionManager.sendCommand(
            "dom_edit_text",
            JSONObject().put("tabUrl", tabUrl).put("nodeId", nodeId).put("text", text)
        ) { loadDomStyles(nodeId) }
    }

    fun deleteDomNode(nodeId: Int) {
        val tabUrl = getActiveTab()?.url.orEmpty()
        extensionManager.sendCommand(
            "dom_delete_node",
            JSONObject().put("tabUrl", tabUrl).put("nodeId", nodeId)
        ) { refreshDomTree() }
    }

    fun loadNetworkDetail(requestId: String) {
        extensionManager.sendCommand("network_detail", JSONObject().put("requestId", requestId)) { res ->
            mainScope.launch { devToolsState.setNetworkDetail(res) }
        }
    }

    fun clearNetworkLog() {
        devToolsState.clearNetwork()
        if (::extensionManager.isInitialized) extensionManager.sendCommand("network_clear")
    }

    fun setNetworkOptions(preserveLog: Boolean, disableCache: Boolean) {
        devToolsState.setPreserveLog(preserveLog)
        devToolsState.setDisableCache(disableCache)
        if (::extensionManager.isInitialized) {
            extensionManager.sendCommand(
                "network_set_options",
                JSONObject().put("preserveLog", preserveLog).put("disableCache", disableCache)
            )
        }
    }

    fun refreshSources() {
        val tabUrl = getActiveTab()?.url.orEmpty()
        if (!::extensionManager.isInitialized || tabUrl == BrowserTabState.ABOUT_HOME) return
        extensionManager.sendCommand("sources_list", JSONObject().put("tabUrl", tabUrl)) { res ->
            mainScope.launch { devToolsState.setSources(res.optJSONArray("items")) }
        }
    }

    fun openSourceAsset(asset: SourceAsset) {
        val tabUrl = getActiveTab()?.url.orEmpty()
        extensionManager.sendCommand(
            "sources_read",
            JSONObject().put("tabUrl", tabUrl).put("url", asset.url).put("kind", asset.kind)
        ) { res ->
            mainScope.launch {
                val txt = if (res.optBoolean("ok", false)) res.optString("content")
                else "// Error loading source: ${res.optString("error", "unavailable")}"
                devToolsState.setActiveSource(asset, txt)
            }
        }
    }

    fun refreshStorage() {
        val tabUrl = getActiveTab()?.url.orEmpty()
        if (!::extensionManager.isInitialized || tabUrl == BrowserTabState.ABOUT_HOME) return
        extensionManager.sendCommand("storage_get", JSONObject().put("tabUrl", tabUrl)) { res ->
            mainScope.launch { devToolsState.updateStorage(res) }
        }
        extensionManager.sendCommand("cookies_op", JSONObject().put("op", "list").put("url", tabUrl)) { res ->
            mainScope.launch {
                if (res.optBoolean("ok", false)) devToolsState.updateCookies(res.optJSONArray("cookies"))
            }
        }
    }

    fun setStorageEntry(scope: String, key: String, value: String) {
        val tabUrl = getActiveTab()?.url.orEmpty()
        extensionManager.sendCommand(
            "storage_set",
            JSONObject().put("tabUrl", tabUrl).put("scope", scope).put("key", key).put("value", value)
        ) { refreshStorage() }
    }

    fun deleteStorageEntry(scope: String, key: String) {
        val tabUrl = getActiveTab()?.url.orEmpty()
        extensionManager.sendCommand(
            "storage_delete",
            JSONObject().put("tabUrl", tabUrl).put("scope", scope).put("key", key)
        ) { refreshStorage() }
    }

    fun runSelfTest() {
        val tabUrl = getActiveTab()?.url.orEmpty()
        if (!::extensionManager.isInitialized) {
            devToolsState.setSelfTestResult(JSONObject().put("evalVal", "ExtensionManager uninitialized"))
            return
        }
        extensionManager.sendCommand("self_test", JSONObject().put("tabUrl", tabUrl)) { res ->
            mainScope.launch { devToolsState.setSelfTestResult(res) }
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
                                DownloadItem(System.currentTimeMillis(), saved.fileName, rawUrl.take(120), saved.mimeType, status = "Saved")
                            )
                            onToast("$savedPrefix: ${saved.displayPath}")
                        }.onFailure { err -> onToast("$failedPrefix: ${err.message}") }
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
                        DownloadItem(System.currentTimeMillis(), saved.fileName, if (rawUrl.startsWith("data:")) "data-uri" else rawUrl, saved.mimeType, status = "Saved")
                    )
                    onToast("$savedPrefix: ${saved.displayPath}")
                }.onFailure { err -> onToast("$failedPrefix: ${err.message}") }
            }
        }
    }

    fun nuclearSessionPurge(doneMessage: String) {
        _isDevToolsOpen.value = false
        _readerArticle.value = null
        if (::extensionManager.isInitialized) extensionManager.dismissPopup()
        sessions.values.forEach { s ->
            if (::extensionManager.isInitialized) extensionManager.detachSessionDelegate(s)
            runCatching { s.close() }
        }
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
        runCatching { devToolsServer?.stop() }
        devToolsServer = null
        if (::extensionManager.isInitialized) extensionManager.dismissPopup()
        sessions.values.forEach { s ->
            if (::extensionManager.isInitialized) extensionManager.detachSessionDelegate(s)
            runCatching { s.close() }
        }
        sessions.clear()
    }

    private fun isXpiInstallUrl(url: String): Boolean {
        val lower = url.lowercase()
        val path = lower.substringBefore('?').substringBefore('#')
        return path.endsWith(".xpi") ||
            (lower.contains("addons.mozilla.org/") && lower.contains("/downloads/"))
    }

    private fun hostOf(url: String): String =
        runCatching { URI(url).host.orEmpty() }.getOrDefault("")

    private fun attachDelegates(tabId: String, session: GeckoSession) {
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny> {
                val uri = request.uri.orEmpty()
                if (isXpiInstallUrl(uri) && ::extensionManager.isInitialized) {
                    extensionManager.installXpiFromUrlAsync(uri)
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                val rewritten = rewriteAmoDesktopUrl(uri)
                if (rewritten != uri) {
                    applyUaPolicyForUrl(session, rewritten, true)
                    session.loadUri(rewritten)
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                val tab = _tabs.value.firstOrNull { it.id == tabId }
                if (uri.contains("addons.mozilla.org", true)) {
                    applyUaPolicyForUrl(session, uri, true)
                } else if (tab != null) {
                    applyUaPolicyForUrl(session, uri, tab.isDesktopMode)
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
                    val curNav = navStates[tabId] ?: TabNavState()
                    val nextNav = NavigationHistoryController.onLocationCommitted(curNav, safeUrl)
                    navStates[tabId] = nextNav
                    // If user is intentionally viewing Home (via Back), ignore late background location commits.
                    if (nextNav.isShowingHome && nextNav.forwardResumeUrl != null) return
                    if (tabId == _activeTabId.value) CrashLogger.lastUrl = safeUrl
                    val host = hostOf(safeUrl)
                    val zoom = if (host.isNotBlank()) store.getDomainZoom(host) else store.settings.value.defaultZoomPercent
                    updateTab(tabId) {
                        it.copy(
                            url = safeUrl,
                            isSecure = safeUrl.startsWith("https://"),
                            crashed = false,
                            zoomPercent = zoom,
                            canGoBack = nextNav.effectiveCanGoBack,
                            canGoForward = nextNav.effectiveCanGoForward
                        )
                    }
                    val title = _tabs.value.firstOrNull { it.id == tabId }?.title ?: safeUrl
                    store.recordHistory(title, safeUrl)
                }
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                val cur = navStates[tabId] ?: TabNavState()
                val next = NavigationHistoryController.onSessionHistoryFlags(cur, canGoBack, cur.sessionCanGoForward)
                navStates[tabId] = next
                syncNavFlagsToTab(tabId, next)
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                val cur = navStates[tabId] ?: TabNavState()
                val next = NavigationHistoryController.onSessionHistoryFlags(cur, cur.sessionCanGoBack, canGoForward)
                navStates[tabId] = next
                syncNavFlagsToTab(tabId, next)
            }
        }

        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                updateTab(tabId) { it.copy(isLoading = true, progress = 10, crashed = false) }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                updateTab(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
            }

            override fun onSecurityChange(
                session: GeckoSession,
                securityInfo: GeckoSession.ProgressDelegate.SecurityInformation
            ) {
                val modeLabel = when (securityInfo.securityMode) {
                    GeckoSession.ProgressDelegate.SecurityInformation.SECURITY_MODE_IDENTIFIED -> "Verified TLS (EV/OV)"
                    GeckoSession.ProgressDelegate.SecurityInformation.SECURITY_MODE_VERIFIED -> "Verified TLS (DV)"
                    else -> "Not Secure"
                }
                val parsedCert = runCatching { CertificateParser.parse(securityInfo.certificate) }.getOrNull()
                val info = SiteSecurityInfo(
                    isSecure = securityInfo.isSecure,
                    securityModeLabel = modeLabel,
                    origin = securityInfo.origin.orEmpty(),
                    host = securityInfo.host.orEmpty(),
                    certificate = parsedCert
                )
                updateTab(tabId) { it.copy(isSecure = securityInfo.isSecure, siteSecurity = info) }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                updateTab(tabId) { it.copy(isLoading = false, progress = if (success) 100 else 0) }
                val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
                if (tab.url == BrowserTabState.ABOUT_HOME) return
                if (store.settings.value.grayscaleMode) {
                    applyGrayscaleToActivePages(true)
                }
                if (tab.zoomPercent != 100 || store.settings.value.forceEnableZoom) {
                    applyZoomToPage(tab.url, tab.zoomPercent)
                }
                if (_isDevToolsOpen.value && tabId == _activeTabId.value) {
                    refreshDomTree()
                    refreshSources()
                }
            }
        }

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                if (!title.isNullOrBlank()) updateTab(tabId) { it.copy(title = title) }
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
                    GeckoSession.ContentDelegate.ContextElement.TYPE_IMAGE ->
                        if (link != null) ContextMenuKind.IMAGE_AND_LINK else ContextMenuKind.IMAGE
                    GeckoSession.ContentDelegate.ContextElement.TYPE_VIDEO -> ContextMenuKind.VIDEO
                    GeckoSession.ContentDelegate.ContextElement.TYPE_AUDIO -> ContextMenuKind.AUDIO
                    else -> when {
                        src != null && link != null -> ContextMenuKind.IMAGE_AND_LINK
                        src != null -> ContextMenuKind.IMAGE
                        link != null -> ContextMenuKind.LINK
                        else -> return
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
                    ?.value ?: "application/octet-stream"

                if (isXpiInstallUrl(url) || contentType.contains("xpinstall", ignoreCase = true)) {
                    if (::extensionManager.isInitialized) extensionManager.installXpiFromUrlAsync(url)
                    return
                }
                if (url.startsWith("data:", true) || url.startsWith("blob:", true)) {
                    val isImg = contentType.startsWith("image/", true) || url.startsWith("data:image/", true)
                    saveMediaFromContextMenu(url, isImg, _tabs.value.firstOrNull { it.id == tabId }?.url, "Saved", "Save failed")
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
                if (list.isEmpty()) { callback.grant(); return }
                runCatching { onAndroidPermissionsRequest(list, callback) }.onFailure { callback.reject() }
            }

            override fun onContentPermissionRequest(
                session: GeckoSession,
                perm: GeckoSession.PermissionDelegate.ContentPermission
            ): GeckoResult<Int> {
                // Handle media autoplay silently (Firefox default: allow muted, block unprompted audio)
                when (perm.permission) {
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE ->
                        return GeckoResult.fromValue(
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        )
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE ->
                        return GeckoResult.fromValue(
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                        )
                }

                // Only prompt the user for real interactive site permissions
                val label = when (perm.permission) {
                    GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION -> "location"
                    GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION -> "notifications"
                    else -> return GeckoResult.fromValue(
                        GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                    )
                }

                val result = GeckoResult<Int>()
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
                val type = if (!video.isNullOrEmpty()) "camera" else "microphone"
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ioScope.launch {
                val dmOk = withContext(Dispatchers.Main) {
                    runCatching {
                        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                            ?: error("DownloadManager unavailable")
                        val req = DownloadManager.Request(Uri.parse(url))
                            .setTitle(fileName)
                            .setMimeType(safeMime)
                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                        val downloadId = dm.enqueue(req)
                        store.addDownload(DownloadItem(downloadId, fileName, url, safeMime, status = "Downloading"))
                        onToast("Downloading: $fileName")
                        true
                    }.getOrDefault(false)
                }
                if (!dmOk) {
                    val saved = MediaSaver.saveFromUrlOrDataUri(context, url, safeMime.startsWith("image/", true), safeMime)
                    withContext(Dispatchers.Main) {
                        saved.onSuccess { res ->
                            store.addDownload(DownloadItem(System.currentTimeMillis(), res.fileName, url, res.mimeType, status = "Saved"))
                            onToast("Saved: ${res.displayPath}")
                        }.onFailure { err -> onToast("Download failed: ${err.message}") }
                    }
                }
            }
            return
        }

        runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val req = DownloadManager.Request(Uri.parse(url))
                .setTitle(fileName)
                .setMimeType(safeMime)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            val downloadId = dm.enqueue(req)
            store.addDownload(DownloadItem(downloadId, fileName, url, safeMime, status = "Downloading"))
            onToast("Downloading: $fileName")
        }.onFailure { err -> onToast("Download failed: ${err.message}") }
    }

    private fun updateTab(tabId: String, transform: (BrowserTabState) -> BrowserTabState) {
        _tabs.value = _tabs.value.map { if (it.id == tabId) transform(it) else it }
    }
}
