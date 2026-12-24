/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import `in`.shriradhakrishnasharnam.anveshaka.agni.BuildConfig
import `in`.shriradhakrishnasharnam.anveshaka.agni.R
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.BrowserStore
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.BrowserTabState
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.ContextMenuTarget
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.DevToolsDockMode
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.HomepagePhotoScale
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.HomepagePhotoStyle
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.SitePermissionPrompt
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.TabManager
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.ThemeMode
import `in`.shriradhakrishnasharnam.anveshaka.agni.themes.AgniFirefoxTheme
import `in`.shriradhakrishnasharnam.anveshaka.agni.themes.FirefoxThemeManager
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.BookmarksSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.ContextMenuSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.DevToolsPanel
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.DownloadsSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.ExtensionPermissionAuditDialog
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.ExtensionsSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.GeckoViewContainer
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.HistorySheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.OverflowMenuSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.ReaderModeView
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.SessionPurgeDialog
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.SettingsScreen
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.SitePermissionDialog
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.TabGridSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.VpnSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriCream
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriGold
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriMagenta
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriSaffron
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriVermilion
import `in`.shriradhakrishnasharnam.anveshaka.agni.vpn.EffectiveVpnState
import `in`.shriradhakrishnasharnam.anveshaka.agni.vpn.WireGuardConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URI

private data class ResolvedChromePalette(
    val frameBg: Color,
    val tabSelectedBg: Color,
    val tabInactiveBg: Color,
    val tabActiveText: Color,
    val tabInactiveText: Color,
    val tabLineColor: Color,
    val toolbarBg: Color,
    val toolbarText: Color,
    val iconTint: Color,
    val fieldBg: Color,
    val fieldText: Color,
    val fieldBorder: Color,
    val hasCustomImage: Boolean
)

@Composable
fun BrowserScreen(
    store: BrowserStore,
    tabManager: TabManager,
    activeFirefoxTheme: AgniFirefoxTheme,
    installedThemes: List<AgniFirefoxTheme>,
    safeModeActive: Boolean,
    pendingSitePermission: SitePermissionPrompt?,
    pendingContextMenu: ContextMenuTarget?,
    onDismissSitePermission: () -> Unit,
    onDismissContextMenu: () -> Unit,
    onPickLocalXpi: () -> Unit,
    onPickLocalThemeXpi: () -> Unit,
    onApplyTheme: (String) -> Unit,
    onDeleteTheme: (String) -> Unit,
    onResetTheme: () -> Unit,
    onPickTabBarImage: () -> Unit,
    onResetTabBarImage: () -> Unit,
    onPickHomePhoto: () -> Unit,
    onResetHomePhoto: () -> Unit,
    onPickWireGuardConf: () -> Unit,
    onShareWireGuardConf: (WireGuardConfig) -> Unit,
    onExportBookmarks: () -> Unit,
    onImportBookmarks: () -> Unit,
    onApplyPrivacySettings: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onRestartNormalMode: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val config = LocalConfiguration.current
    val isTablet = config.smallestScreenWidthDp >= 600 || config.screenWidthDp >= 720
    val isWideLandscape = config.screenWidthDp >= 840

    val tabs by tabManager.tabs.collectAsState()
    val activeTabId by tabManager.activeTabId.collectAsState()
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
    val settings by store.settings.collectAsState()
    val bookmarks by store.bookmarks.collectAsState()
    val history by store.history.collectAsState()
    val downloads by store.downloads.collectAsState()
    val extensions by tabManager.extensionManager.extensions.collectAsState()
    val extStatus by tabManager.extensionManager.statusMessage.collectAsState()
    val pendingAudit by tabManager.extensionManager.pendingAudit.collectAsState()
    val isDevToolsOpen by tabManager.isDevToolsOpen.collectAsState()
    val dockMode by tabManager.devToolsDockMode.collectAsState()
    val readerArticle by tabManager.readerArticle.collectAsState()
    val zoomHudPercent by tabManager.zoomHudPercent.collectAsState()
    val systemVpn by tabManager.vpnManager.systemVpnActive.collectAsState()
    val orbotListening by tabManager.vpnManager.orbotListening.collectAsState()
    val siteRules by store.vpnSiteRules.collectAsState()

    val effectiveVpn = remember(settings, systemVpn, orbotListening) {
        tabManager.vpnManager.computeEffectiveState(settings)
    }
    val vpnActive = effectiveVpn != EffectiveVpnState.OFF_DIRECT && effectiveVpn != EffectiveVpnState.ORBOT_WAITING
    val vpnBadgeText = when (effectiveVpn) {
        EffectiveVpnState.SYSTEM_VPN_ACTIVE -> stringResource(R.string.vpn_state_system)
        EffectiveVpnState.ORBOT_ACTIVE -> stringResource(R.string.vpn_state_orbot_active)
        EffectiveVpnState.ORBOT_WAITING -> stringResource(R.string.vpn_state_orbot_waiting)
        EffectiveVpnState.WIREGUARD_READY_HANDOFF -> stringResource(R.string.vpn_state_wireguard)
        EffectiveVpnState.PROXY_ACTIVE -> stringResource(R.string.vpn_state_proxy)
        EffectiveVpnState.OFF_DIRECT -> stringResource(R.string.vpn_state_off)
    }

    // Async OOM-safe header image decoding
    val effectiveImagePath = settings.tabBarBgImagePath
        ?: activeFirefoxTheme.themeFrameImagePath
        ?: activeFirefoxTheme.additionalBackgroundPaths.firstOrNull()
    val imageCacheKey = "${effectiveImagePath.orEmpty()}_${settings.tabBarBgVersion}_${activeFirefoxTheme.versionStamp}"
    var headerBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(imageCacheKey) {
        headerBitmap = if (effectiveImagePath.isNullOrBlank()) null
        else withContext(Dispatchers.IO) {
            FirefoxThemeManager.decodeSampledBitmap(effectiveImagePath, 1920, 720)?.asImageBitmap()
        }
    }

    // Async OOM-safe custom homepage showcase photo decoding
    val homePhotoPath = settings.homePhotoPath
    val homePhotoKey = "${homePhotoPath.orEmpty()}_${settings.homePhotoVersion}"
    var homePhotoBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(homePhotoKey) {
        homePhotoBitmap = if (homePhotoPath.isNullOrBlank()) null
        else withContext(Dispatchers.IO) {
            FirefoxThemeManager.decodeSampledBitmap(homePhotoPath, 1600, 1200)?.asImageBitmap()
        }
    }

    val grayscaleFilter = remember(settings.grayscaleMode) {
        if (settings.grayscaleMode) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else null
    }

    val colorScheme = MaterialTheme.colorScheme
    val chrome = remember(activeFirefoxTheme, colorScheme, headerBitmap, settings.grayscaleMode) {
        val fx = if (settings.grayscaleMode) AgniFirefoxTheme.DEFAULT else activeFirefoxTheme
        val frameColor = fx.effectiveFrameColor?.let { Color(it) } ?: colorScheme.surfaceVariant
        val toolbarColor = fx.toolbar?.let { Color(it) } ?: colorScheme.surface
        val toolbarTextColor = fx.toolbarText?.let { Color(it) }
            ?: Color(FirefoxThemeManager.blendContrastFallback(toolbarColor.toArgb()))
        val tabSelectedColor = fx.tabSelected?.let { Color(it) } ?: toolbarColor
        val tabActiveTextColor = fx.effectiveActiveTabText?.let { Color(it) }
            ?: Color(FirefoxThemeManager.blendContrastFallback(tabSelectedColor.toArgb()))
        val tabInactiveTextColor = fx.effectiveInactiveTabText?.let { Color(it) }
            ?: Color(FirefoxThemeManager.blendContrastFallback(frameColor.toArgb()))
        val fieldColor = fx.toolbarField?.let { Color(it) } ?: colorScheme.surfaceVariant
        val fieldTextColor = fx.toolbarFieldText?.let { Color(it) }
            ?: Color(FirefoxThemeManager.blendContrastFallback(fieldColor.toArgb()))
        val fieldBorderColor = (fx.toolbarFieldBorder ?: fx.toolbarFieldFocus)?.let { Color(it) }
            ?: colorScheme.outline.copy(alpha = 0.55f)
        val iconColor = fx.effectiveIconTint?.let { Color(it) } ?: toolbarTextColor

        ResolvedChromePalette(
            frameBg = frameColor,
            tabSelectedBg = tabSelectedColor,
            tabInactiveBg = if (headerBitmap != null) Color.Black.copy(alpha = 0.28f) else Color.Transparent,
            tabActiveText = tabActiveTextColor,
            tabInactiveText = tabInactiveTextColor,
            tabLineColor = fx.tabLine?.let { Color(it) } ?: colorScheme.primary,
            toolbarBg = toolbarColor,
            toolbarText = toolbarTextColor,
            iconTint = iconColor,
            fieldBg = fieldColor,
            fieldText = fieldTextColor,
            fieldBorder = fieldBorderColor,
            hasCustomImage = headerBitmap != null
        )
    }

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val isLightBar = chrome.frameBg.luminance() > 0.55f
        runCatching {
            val controller = WindowInsetsControllerCompat(window, view)
            controller.isAppearanceLightStatusBars = isLightBar && !chrome.hasCustomImage
            controller.isAppearanceLightNavigationBars = colorScheme.background.luminance() > 0.55f
        }
    }

    var addressInput by remember { mutableStateOf("") }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var showTabGrid by remember { mutableStateOf(false) }
    var showExtensions by remember { mutableStateOf(false) }
    var extensionsInitialTab by remember { mutableIntStateOf(0) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showDownloads by remember { mutableStateOf(false) }
    var showVpnSheet by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showOverflow by remember { mutableStateOf(false) }
    var showPurgeDialog by remember { mutableStateOf(false) }
    var devToolsSplitFraction by remember { mutableFloatStateOf(0.42f) }

    val purgeDoneText = stringResource(R.string.session_purge_done)
    val copiedText = stringResource(R.string.copied_toast)
    val bookmarkSavedText = stringResource(R.string.bookmark_added)
    val actionErrPrefix = stringResource(R.string.action_error_prefix)
    val savedPrefix = stringResource(R.string.media_saved_toast)
    val saveFailPrefix = stringResource(R.string.media_save_failed_toast)

    val shareText: (String) -> Unit = { url ->
        runCatching {
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, url)
            }
            context.startActivity(Intent.createChooser(share, null))
        }.onFailure { onToast("$actionErrPrefix: ${it.message}") }
    }
    val copyText: (String) -> Unit = { text ->
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("url", text))
            onToast(copiedText)
        }.onFailure { onToast("$actionErrPrefix: ${it.message}") }
    }

    LaunchedEffect(activeTab?.id, activeTab?.url) {
        val u = activeTab?.url.orEmpty()
        addressInput = if (u == BrowserTabState.ABOUT_HOME) "" else u
    }

    // Full-screen modern Settings destination
    if (showSettingsScreen) {
        SettingsScreen(
            settings = settings,
            vpnBadgeText = vpnBadgeText,
            onBack = { showSettingsScreen = false },
            onUpdateSettings = { transform ->
                store.updateSettings(transform)
                onApplyPrivacySettings()
            },
            onLanguageChange = onLanguageChange,
            onOpenThemesSheet = {
                showSettingsScreen = false
                tabManager.refreshExtensionsSafe()
                extensionsInitialTab = 1
                showExtensions = true
            },
            onOpenExtensionsSheet = {
                showSettingsScreen = false
                tabManager.refreshExtensionsSafe()
                extensionsInitialTab = 0
                showExtensions = true
            },
            onOpenVpnSheet = {
                showSettingsScreen = false
                showVpnSheet = true
            },
            onOpenDevTools = {
                showSettingsScreen = false
                tabManager.openDevTools()
            },
            onPickTabBarImage = onPickTabBarImage,
            onResetTabBarImage = onResetTabBarImage,
            onPickHomePhoto = onPickHomePhoto,
            onResetHomePhoto = onResetHomePhoto,
            onOpenUrl = { url -> tabManager.createTab(url, switchTo = true) },
            onSessionPurge = { showPurgeDialog = true },
            onToast = onToast
        )
        return
    }

    val isBookmarked = activeTab != null && store.isBookmarked(activeTab.url)
    val dimAlpha = settings.tabBarBgDimAlpha.coerceIn(0f, 0.85f)
    val isWebArticleCandidate = activeTab != null && activeTab.url.startsWith("http")

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (safeModeActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        stringResource(R.string.safe_mode_banner),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRestartNormalMode, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                        Text(stringResource(R.string.exit_safe_mode), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isTablet) {
                Box(modifier = Modifier.fillMaxWidth().background(chrome.frameBg)) {
                    val bmp = headerBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = grayscaleFilter,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = (dimAlpha * 0.72f).coerceIn(0f, 0.85f)),
                                            Color.Black.copy(alpha = dimAlpha.coerceIn(0f, 0.88f))
                                        )
                                    )
                                )
                        )
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        TabletTabStrip(
                            tabs = tabs,
                            activeTabId = activeTabId,
                            chrome = chrome,
                            onSelect = { tabManager.switchToTab(it) },
                            onClose = { tabManager.closeTab(it) },
                            onNewTab = { tabManager.createTab(BrowserTabState.ABOUT_HOME, true) }
                        )
                        ResponsiveTabletToolbar(
                            activeTab = activeTab,
                            addressInput = addressInput,
                            isBookmarked = isBookmarked,
                            isWebPage = isWebArticleCandidate,
                            isDevToolsOpen = isDevToolsOpen,
                            vpnActive = vpnActive,
                            chrome = chrome,
                            onAddressChange = { addressInput = it },
                            onSubmitUrl = { tabManager.loadInput(addressInput) },
                            onBack = { tabManager.goBack() },
                            onForward = { tabManager.goForward() },
                            onReloadOrStop = { if (activeTab?.isLoading == true) tabManager.stop() else tabManager.reload() },
                            onHome = { tabManager.loadInput(BrowserTabState.ABOUT_HOME) },
                            onToggleReader = { tabManager.toggleReaderMode() },
                            onToggleBookmark = {
                                activeTab?.let {
                                    if (store.isBookmarked(it.url)) bookmarks.firstOrNull { b -> b.url == it.url }?.let { b -> store.removeBookmark(b.id) }
                                    else { store.addBookmark(it.title, it.url); onToast(bookmarkSavedText) }
                                }
                            },
                            onOpenVpn = { showVpnSheet = true },
                            onOpenBookmarks = { showBookmarks = true },
                            onOpenDownloads = { showDownloads = true },
                            onToggleDevTools = { if (isDevToolsOpen) tabManager.closeDevTools() else tabManager.openDevTools() },
                            onOpenExtensions = {
                                tabManager.refreshExtensionsSafe()
                                extensionsInitialTab = 0
                                showExtensions = true
                            },
                            onOpenOverflow = { showOverflow = true }
                        )
                    }
                }
            }

            if (activeTab?.isLoading == true) {
                LinearProgressIndicator(
                    progress = { (activeTab.progress.coerceIn(0, 100) / 100f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (showFindBar) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    OutlinedTextField(
                        value = findQuery,
                        onValueChange = { findQuery = it; tabManager.findInPage(it, true) },
                        placeholder = { Text(stringResource(R.string.find_placeholder)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { tabManager.findInPage(findQuery, false) }) { Text("↑") }
                    TextButton(onClick = { tabManager.findInPage(findQuery, true) }) { Text("↓") }
                    IconButton(onClick = { showFindBar = false; findQuery = ""; tabManager.clearFind() }) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.close))
                    }
                }
            }

            // Main content area + Native DevTools Split Pane / Full Sheet
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val activeContent: @Composable (Modifier) -> Unit = { mod ->
                    val article = readerArticle
                    when {
                        article != null -> ReaderModeView(
                            article = article,
                            settings = settings,
                            onUpdateSettings = { transform -> store.updateSettings(transform) },
                            onExit = { tabManager.exitReaderMode() },
                            modifier = mod
                        )
                        activeTab?.crashed == true -> TabCrashedRecoveryView(
                            modifier = mod,
                            onReload = { tabManager.recoverCrashedTab(activeTab.id) },
                            onGoHome = { tabManager.loadInput(BrowserTabState.ABOUT_HOME) }
                        )
                        activeTab == null || activeTab.url == BrowserTabState.ABOUT_HOME -> ShriHomeDashboard(
                            modifier = mod,
                            showQuickLinks = settings.showQuickLinks,
                            homePhotoBitmap = homePhotoBitmap,
                            homePhotoScale = settings.homePhotoScale,
                            homePhotoStyle = settings.homePhotoStyle,
                            homePhotoDimAlpha = settings.homePhotoDimAlpha,
                            homePhotoFilter = if (settings.homePhotoSyncGrayscale) grayscaleFilter else null,
                            onNavigate = { url -> tabManager.loadInput(url) },
                            onOpenExtensions = { tabManager.refreshExtensionsSafe(); extensionsInitialTab = 0; showExtensions = true },
                            onOpenThemes = { tabManager.refreshExtensionsSafe(); extensionsInitialTab = 1; showExtensions = true },
                            onOpenDevTools = { tabManager.openDevTools() },
                            onPickHomePhoto = onPickHomePhoto,
                            onLanguageChange = onLanguageChange,
                            currentLang = settings.languageTag
                        )
                        else -> GeckoViewContainer(
                            session = tabManager.getSession(activeTab.id),
                            modifier = mod
                        )
                    }
                }

                val devToolsPanelComposable: @Composable (Modifier) -> Unit = { dtMod ->
                    DevToolsPanel(
                        state = tabManager.devToolsState,
                        onEval = { tabManager.evalConsoleExpression(it) },
                        onClearConsole = { tabManager.devToolsState.clearConsole() },
                        onRefreshDom = { tabManager.refreshDomTree() },
                        onLoadDomChildren = { tabManager.loadDomChildren(it) },
                        onSelectDomNode = { tabManager.loadDomStyles(it) },
                        onTogglePicker = { tabManager.toggleDomPicker() },
                        onEditDomStyle = { id, css -> tabManager.editDomStyle(id, css) },
                        onEditDomText = { id, txt -> tabManager.editDomText(id, txt) },
                        onDeleteDomNode = { tabManager.deleteDomNode(it) },
                        onSelectNetwork = { tabManager.loadNetworkDetail(it) },
                        onClearNetwork = { tabManager.clearNetworkLog() },
                        onNetworkOptions = { p, c -> tabManager.setNetworkOptions(p, c) },
                        onRefreshSources = { tabManager.refreshSources() },
                        onOpenSource = { tabManager.openSourceAsset(it) },
                        onRefreshStorage = { tabManager.refreshStorage() },
                        onSetStorage = { s, k, v -> tabManager.setStorageEntry(s, k, v) },
                        onDeleteStorage = { s, k -> tabManager.deleteStorageEntry(s, k) },
                        onRunSelfTest = { tabManager.runSelfTest() },
                        onCopyText = copyText,
                        onCycleDock = { tabManager.cycleDevToolsDockMode() },
                        onClose = { tabManager.closeDevTools() },
                        modifier = dtMod
                    )
                }

                if (isDevToolsOpen) {
                    when {
                        !isTablet || dockMode == DevToolsDockMode.FULL_SHEET -> devToolsPanelComposable(Modifier.fillMaxSize())
                        dockMode == DevToolsDockMode.BOTTOM -> Column(modifier = Modifier.fillMaxSize()) {
                            activeContent(Modifier.weight(1f - devToolsSplitFraction).fillMaxWidth())
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .pointerInput(Unit) { detectDragGestures { _, d -> devToolsSplitFraction = (devToolsSplitFraction - d.y / 1200f).coerceIn(0.24f, 0.72f) } }
                            )
                            devToolsPanelComposable(Modifier.weight(devToolsSplitFraction).fillMaxWidth())
                        }
                        else -> Row(modifier = Modifier.fillMaxSize()) {
                            activeContent(Modifier.weight(1f - devToolsSplitFraction).fillMaxHeight())
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .pointerInput(Unit) { detectDragGestures { _, d -> devToolsSplitFraction = (devToolsSplitFraction - d.x / 1600f).coerceIn(0.26f, 0.68f) } }
                            )
                            devToolsPanelComposable(Modifier.weight(devToolsSplitFraction).fillMaxHeight())
                        }
                    }
                } else {
                    activeContent(Modifier.fillMaxSize())
                }

                // Floating Zoom HUD pill
                zoomHudPercent?.let { pct ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        shadowElevation = 6.dp,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp)
                    ) {
                        Text("$pct%", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                    }
                }
            }

            // Phone bottom address bar
            if (!isTablet) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().background(chrome.toolbarBg).padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    AddressBarPill(
                        value = addressInput,
                        isSecure = activeTab?.isSecure == true,
                        isBookmarked = isBookmarked,
                        isWebPage = isWebArticleCandidate,
                        isReaderActive = readerArticle != null,
                        showBookmarkInside = false,
                        chrome = chrome,
                        onValueChange = { addressInput = it },
                        onSubmit = { tabManager.loadInput(addressInput) },
                        onToggleReader = { tabManager.toggleReaderMode() },
                        onToggleBookmark = {},
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showVpnSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.Shield, stringResource(R.string.vpn_title), tint = if (vpnActive) chrome.tabLineColor else chrome.iconTint, modifier = Modifier.size(20.dp))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(2.dp, chrome.iconTint, RoundedCornerShape(8.dp))
                            .clickable { showTabGrid = true }
                    ) {
                        Text("${tabs.size}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = chrome.iconTint)
                    }
                    IconButton(onClick = { showOverflow = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.MoreVert, stringResource(R.string.more_options), tint = chrome.iconTint)
                    }
                }
            }
        }
    }

    // Modern Expressive Overflow Menu Sheet
    if (showOverflow) {
        OverflowMenuSheet(
            isWideScreen = isWideLandscape,
            activeTab = activeTab,
            themeMode = settings.themeMode,
            grayscaleMode = settings.grayscaleMode,
            vpnBadgeText = vpnBadgeText,
            vpnActive = vpnActive,
            onDismiss = { showOverflow = false },
            onOpenHistory = { showHistory = true },
            onOpenBookmarks = { showBookmarks = true },
            onOpenDownloads = { showDownloads = true },
            onNewTab = { tabManager.createTab(BrowserTabState.ABOUT_HOME, true) },
            onZoomOut = { tabManager.adjustZoom(-15) },
            onZoomReset = { tabManager.adjustZoom(0) },
            onZoomIn = { tabManager.adjustZoom(+15) },
            onToggleDesktop = { tabManager.toggleDesktopMode() },
            onToggleReader = { tabManager.toggleReaderMode() },
            onToggleDarkLight = {
                val next = if (settings.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                store.updateSettings { it.copy(themeMode = next) }
            },
            onToggleGrayscale = { tabManager.toggleGrayscale() },
            onToggleFind = { showFindBar = true },
            onOpenVpn = { showVpnSheet = true },
            onOpenExtensions = { tabManager.refreshExtensionsSafe(); extensionsInitialTab = 0; showExtensions = true },
            onOpenDevTools = { tabManager.openDevTools() },
            onCopyUrl = { activeTab?.url?.let(copyText) },
            onShareUrl = { activeTab?.url?.let(shareText) },
            onOpenSettings = { showSettingsScreen = true },
            onSessionPurge = { showPurgeDialog = true }
        )
    }

    if (showVpnSheet) {
        val activeUrl = activeTab?.url.orEmpty()
        val activeHost = runCatching { URI(activeUrl).host.orEmpty() }.getOrDefault("")
        val activeRule = siteRules[activeHost.lowercase()] ?: store.getVpnSiteRule(activeHost)
        VpnSheet(
            settings = settings,
            vpnManager = tabManager.vpnManager,
            activeUrl = activeUrl,
            activeSiteRule = activeRule,
            onUpdateSettings = { transform ->
                store.updateSettings(transform)
                onApplyPrivacySettings()
            },
            onSetSiteRule = { host, rule ->
                store.setVpnSiteRule(host, rule)
                tabManager.pushProxyConfigToExtension()
            },
            onPickWireGuardConf = onPickWireGuardConf,
            onShareWireGuardConf = onShareWireGuardConf,
            onOpenUrl = { url -> tabManager.createTab(url, switchTo = true) },
            onToast = onToast,
            onDismiss = { showVpnSheet = false }
        )
    }

    if (showTabGrid) {
        TabGridSheet(
            tabs = tabs,
            activeTabId = activeTabId,
            onSelectTab = { tabManager.switchToTab(it) },
            onCloseTab = { tabManager.closeTab(it) },
            onNewTab = { tabManager.createTab(BrowserTabState.ABOUT_HOME, true) },
            onPurgeAll = { showPurgeDialog = true },
            onDismiss = { showTabGrid = false }
        )
    }

    if (showExtensions) {
        ExtensionsSheet(
            initialTab = extensionsInitialTab,
            extensions = extensions,
            installedThemes = installedThemes,
            activeTheme = activeFirefoxTheme,
            settings = settings,
            statusMessage = extStatus,
            onInstallFromUrl = { url -> scope.launch { tabManager.extensionManager.installFromAmoOrUrl(url) } },
            onPickLocalXpi = onPickLocalXpi,
            onPickLocalThemeXpi = onPickLocalThemeXpi,
            onBrowseFirefoxThemes = { tabManager.createTab("https://addons.mozilla.org/en-US/firefox/themes/", true) },
            onApplyTheme = onApplyTheme,
            onDeleteTheme = onDeleteTheme,
            onResetTheme = onResetTheme,
            onPickTabBarImage = onPickTabBarImage,
            onResetTabBarImage = onResetTabBarImage,
            onDimAlphaChange = { v -> store.updateSettings { it.copy(tabBarBgDimAlpha = v) } },
            onToggleEnabled = { id, en -> tabManager.extensionManager.setEnabled(id, en) },
            onOpenPopup = { id ->
                showExtensions = false
                tabManager.createTab(tabManager.extensionManager.getPopupUrl(id), switchTo = true)
            },
            onOpenOptions = { id -> tabManager.extensionManager.openOptions(id); showExtensions = false },
            onUninstall = { id -> tabManager.extensionManager.uninstall(id) },
            onDismiss = { showExtensions = false }
        )
    }

    if (showBookmarks) {
        BookmarksSheet(
            bookmarks = bookmarks,
            currentTitle = activeTab?.title.orEmpty(),
            currentUrl = activeTab?.url.orEmpty(),
            onAddCurrent = { t, u -> store.addBookmark(t, u); onToast(bookmarkSavedText) },
            onOpenUrl = { url -> tabManager.loadInput(url) },
            onRemove = { id -> store.removeBookmark(id) },
            onExportJson = onExportBookmarks,
            onImportJson = onImportBookmarks,
            onDismiss = { showBookmarks = false }
        )
    }

    if (showHistory) {
        HistorySheet(
            history = history,
            onOpenUrl = { url -> tabManager.loadInput(url) },
            onClearHistory = { store.clearHistory() },
            onDismiss = { showHistory = false }
        )
    }

    if (showDownloads) {
        DownloadsSheet(downloads = downloads, onRemove = { store.removeDownload(it) }, onDismiss = { showDownloads = false })
    }

    pendingContextMenu?.let { target ->
        ContextMenuSheet(
            target = target,
            onSaveImage = { url -> tabManager.saveMediaFromContextMenu(url, true, target.pageUrl ?: activeTab?.url, savedPrefix, saveFailPrefix) },
            onSaveMedia = { url -> tabManager.saveMediaFromContextMenu(url, false, target.pageUrl ?: activeTab?.url, savedPrefix, saveFailPrefix) },
            onOpenInNewTab = { url -> tabManager.createTab(url, true) },
            onOpenInBackgroundTab = { url -> tabManager.openInBackgroundTab(url) },
            onCopyUrl = copyText,
            onShareUrl = shareText,
            onDismiss = onDismissContextMenu
        )
    }

    pendingAudit?.let { ExtensionPermissionAuditDialog(it) }
    pendingSitePermission?.let { SitePermissionDialog(it, onDismissSitePermission) }

    if (showPurgeDialog) {
        SessionPurgeDialog(onConfirm = { tabManager.nuclearSessionPurge(purgeDoneText) }, onDismiss = { showPurgeDialog = false })
    }
}

@Composable
private fun TabletTabStrip(
    tabs: List<BrowserTabState>,
    activeTabId: String?,
    chrome: ResolvedChromePalette,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
    onNewTab: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (chrome.hasCustomImage) Color.Transparent else chrome.frameBg)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        tabs.forEach { tab ->
            val selected = tab.id == activeTabId
            val textColor = when {
                selected -> chrome.tabActiveText
                chrome.hasCustomImage -> Color.White
                else -> chrome.tabInactiveText
            }
            Column(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .background(if (selected) chrome.tabSelectedBg.copy(alpha = if (chrome.hasCustomImage) 0.92f else 1f) else chrome.tabInactiveBg)
                    .clickable { onSelect(tab.id) }
            ) {
                if (selected) Box(modifier = Modifier.width(172.dp).height(2.5.dp).background(chrome.tabLineColor))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 5.dp, bottom = 5.dp)
                ) {
                    Text(
                        tab.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = textColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.width(136.dp)
                    )
                    IconButton(onClick = { onClose(tab.id) }, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.close_tab), tint = textColor, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        IconButton(onClick = onNewTab, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Outlined.Add, stringResource(R.string.new_tab), tint = if (chrome.hasCustomImage) Color.White else chrome.iconTint)
        }
    }
}

@Composable
private fun AddressBarPill(
    value: String,
    isSecure: Boolean,
    isBookmarked: Boolean,
    isWebPage: Boolean,
    isReaderActive: Boolean,
    showBookmarkInside: Boolean,
    chrome: ResolvedChromePalette,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onToggleReader: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(chrome.fieldBg.copy(alpha = if (chrome.hasCustomImage) 0.94f else 1f))
            .border(1.dp, chrome.fieldBorder, RoundedCornerShape(22.dp))
            .padding(horizontal = 10.dp)
    ) {
        Icon(
            if (isSecure) Icons.Outlined.Lock else Icons.Outlined.Public,
            null,
            tint = if (isSecure) chrome.tabLineColor else chrome.fieldText.copy(alpha = 0.72f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(stringResource(R.string.search_or_enter_url), color = chrome.fieldText.copy(alpha = 0.6f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = chrome.fieldText, fontSize = 14.sp),
                cursorBrush = SolidColor(chrome.fieldText),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (isWebPage) {
            IconButton(onClick = onToggleReader, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Outlined.MenuBook,
                    stringResource(R.string.reader_mode),
                    tint = if (isReaderActive) chrome.tabLineColor else chrome.fieldText.copy(alpha = 0.72f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Outlined.Close, stringResource(R.string.close), tint = chrome.fieldText.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
            }
        }
        if (showBookmarkInside) {
            IconButton(onClick = onToggleBookmark, modifier = Modifier.size(28.dp)) {
                Icon(
                    if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                    stringResource(R.string.bookmark_page),
                    tint = if (isBookmarked) chrome.tabLineColor else chrome.fieldText.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ResponsiveTabletToolbar(
    activeTab: BrowserTabState?,
    addressInput: String,
    isBookmarked: Boolean,
    isWebPage: Boolean,
    isDevToolsOpen: Boolean,
    vpnActive: Boolean,
    chrome: ResolvedChromePalette,
    onAddressChange: (String) -> Unit,
    onSubmitUrl: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onHome: () -> Unit,
    onToggleReader: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenVpn: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDownloads: () -> Unit,
    onToggleDevTools: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenOverflow: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (chrome.hasCustomImage) chrome.toolbarBg.copy(alpha = 0.72f) else chrome.toolbarBg)
    ) {
        val isWideLandscape = maxWidth >= 840.dp
        val navBtnSize = 40.dp

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            IconButton(onClick = onBack, enabled = activeTab?.canGoBack == true, modifier = Modifier.size(navBtnSize)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back), tint = if (activeTab?.canGoBack == true) chrome.iconTint else chrome.iconTint.copy(alpha = 0.35f), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onForward, enabled = activeTab?.canGoForward == true, modifier = Modifier.size(navBtnSize)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, stringResource(R.string.forward), tint = if (activeTab?.canGoForward == true) chrome.iconTint else chrome.iconTint.copy(alpha = 0.35f), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onReloadOrStop, modifier = Modifier.size(navBtnSize)) {
                Icon(if (activeTab?.isLoading == true) Icons.Outlined.Close else Icons.Outlined.Refresh, stringResource(if (activeTab?.isLoading == true) R.string.stop else R.string.reload), tint = chrome.iconTint, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onHome, modifier = Modifier.size(navBtnSize)) {
                Icon(Icons.Outlined.Home, stringResource(R.string.home), tint = chrome.iconTint, modifier = Modifier.size(20.dp))
            }

            AddressBarPill(
                value = addressInput,
                isSecure = activeTab?.isSecure == true,
                isBookmarked = isBookmarked,
                isWebPage = isWebPage,
                isReaderActive = activeTab?.isReaderMode == true,
                showBookmarkInside = true,
                chrome = chrome,
                onValueChange = onAddressChange,
                onSubmit = onSubmitUrl,
                onToggleReader = onToggleReader,
                onToggleBookmark = onToggleBookmark,
                modifier = Modifier.weight(1f).widthIn(min = 220.dp).padding(horizontal = 4.dp)
            )

            // Shield / VPN button with live status dot
            Box(contentAlignment = Alignment.Center) {
                IconButton(onClick = onOpenVpn, modifier = Modifier.size(navBtnSize)) {
                    Icon(Icons.Outlined.Shield, stringResource(R.string.vpn_title), tint = if (vpnActive) chrome.tabLineColor else chrome.iconTint, modifier = Modifier.size(20.dp))
                }
                if (vpnActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF50))
                    )
                }
            }

            if (isWideLandscape) {
                IconButton(onClick = onOpenBookmarks, modifier = Modifier.size(navBtnSize)) {
                    Icon(Icons.Outlined.Bookmark, stringResource(R.string.bookmarks), tint = chrome.iconTint, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onOpenDownloads, modifier = Modifier.size(navBtnSize)) {
                    Icon(Icons.Outlined.Download, stringResource(R.string.downloads), tint = chrome.iconTint, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onToggleDevTools, modifier = Modifier.size(navBtnSize)) {
                    Icon(Icons.Outlined.Code, stringResource(R.string.devtools), tint = if (isDevToolsOpen) chrome.tabLineColor else chrome.iconTint, modifier = Modifier.size(20.dp))
                }
            }

            IconButton(onClick = onOpenExtensions, modifier = Modifier.size(navBtnSize)) {
                Icon(Icons.Outlined.Extension, stringResource(R.string.extensions), tint = chrome.iconTint, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onOpenOverflow, modifier = Modifier.size(navBtnSize)) {
                Icon(Icons.Outlined.MoreVert, stringResource(R.string.more_options), tint = chrome.iconTint, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun TabCrashedRecoveryView(modifier: Modifier = Modifier, onReload: () -> Unit, onGoHome: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxSize().padding(28.dp)
    ) {
        Icon(Icons.Outlined.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.tab_crashed_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.tab_crashed_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onReload) { Text(stringResource(R.string.reload)) }
            OutlinedButton(onClick = onGoHome) { Text(stringResource(R.string.home)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ShriHomeDashboard(
    modifier: Modifier = Modifier,
    showQuickLinks: Boolean,
    homePhotoBitmap: ImageBitmap?,
    homePhotoScale: HomepagePhotoScale,
    homePhotoStyle: HomepagePhotoStyle,
    homePhotoDimAlpha: Float,
    homePhotoFilter: ColorFilter?,
    onNavigate: (String) -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenDevTools: () -> Unit,
    onPickHomePhoto: () -> Unit,
    onLanguageChange: (String) -> Unit,
    currentLang: String
) {
    var homeQuery by remember { mutableStateOf("") }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 28.dp, bottom = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(ShriSaffron, ShriVermilion, ShriMagenta)))
                    .border(3.dp, ShriGold, RoundedCornerShape(18.dp))
            ) {
                Text("श्री", color = ShriCream, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(stringResource(R.string.engine_badge), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.new_tab_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("hi" to "हिन्दी", "en" to "English", "sa" to "संस्कृतम्").forEach { (tag, label) ->
                    val active = currentLang == tag
                    Text(
                        label,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onLanguageChange(tag) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = homeQuery,
                onValueChange = { homeQuery = it },
                placeholder = { Text(stringResource(R.string.search_or_enter_url)) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (homeQuery.isNotBlank()) onNavigate(homeQuery) }),
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            )

            if (showQuickLinks) {
                Spacer(Modifier.height(22.dp))
                Text(stringResource(R.string.quick_links), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickLinkCard("Firefox Add-ons", "addons.mozilla.org") { onNavigate("https://addons.mozilla.org/en-US/firefox/extensions/") }
                    QuickLinkCard(stringResource(R.string.themes_tab_label), "addons.mozilla.org") { onOpenThemes() }
                    QuickLinkCard("DuckDuckGo", "duckduckgo.com") { onNavigate("https://duckduckgo.com/") }
                    QuickLinkCard("Startpage", "startpage.com") { onNavigate("https://www.startpage.com/") }
                    QuickLinkCard("Wikipedia", "wikipedia.org") { onNavigate("https://en.wikipedia.org/") }
                    QuickLinkCard("Shri Portal", "shriradhakrishnasharnam") { onNavigate(BuildConfig.OFFICIAL_PORTAL) }
                    QuickLinkCard(stringResource(R.string.extensions), ".xpi Manager") { onOpenExtensions() }
                    QuickLinkCard(stringResource(R.string.devtools), "Console • DOM • Network") { onOpenDevTools() }
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.brand_initiative), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            TextButton(onClick = { onNavigate(BuildConfig.SOURCE_URL) }) {
                Text(stringResource(R.string.source_code_label), style = MaterialTheme.typography.labelMedium)
            }
        }

        // Custom Home Showcase Photo Slot BELOW "Source Code (GNU AGPLv3)"
        // Default: clean & blank (discrete long-press target to upload photo offline)
        if (homePhotoBitmap != null) {
            val isEdge = homePhotoStyle == HomepagePhotoStyle.EDGE_TO_EDGE
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isEdge) 0.dp else 24.dp)
                    .widthIn(max = if (isEdge) 1600.dp else 920.dp)
                    .let { if (isEdge) it else it.clip(RoundedCornerShape(20.dp)) }
                    .combinedClickable(onClick = {}, onLongClick = onPickHomePhoto)
            ) {
                Image(
                    bitmap = homePhotoBitmap,
                    contentDescription = stringResource(R.string.home_photo_title),
                    contentScale = if (homePhotoScale == HomepagePhotoScale.FIT) ContentScale.Fit else ContentScale.Crop,
                    colorFilter = homePhotoFilter,
                    modifier = Modifier.fillMaxWidth()
                )
                if (homePhotoDimAlpha > 0f) {
                    Box(modifier = Modifier.matchParentSize().background(Color.Black.copy(alpha = homePhotoDimAlpha)))
                }
            }
        } else {
            // Blank, uncluttered default area with long-press shortcut to add a personal photo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .combinedClickable(onClick = {}, onLongClick = onPickHomePhoto)
            )
        }
    }
}

@Composable
private fun QuickLinkCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.widthIn(min = 156.dp, max = 210.dp).clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
