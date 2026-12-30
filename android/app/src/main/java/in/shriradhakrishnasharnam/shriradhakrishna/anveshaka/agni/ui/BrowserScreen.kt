/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.extensions.ExtensionStoreClient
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.BuildConfig
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.R
import androidx.compose.foundation.isSystemInDarkTheme
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DeveloperGate
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.HomepageWallpaperMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserStore
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserTabState
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ContextMenuTarget
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DevToolsDockMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.HomepagePhotoScale
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.HomepagePhotoStyle
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.SitePermissionPrompt
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.TabManager
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ThemeMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ToolbarPosition
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.TrackingProtectionLevel
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.themes.AgniFirefoxTheme
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.themes.FirefoxThemeManager
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.BookmarksSheet
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.ContextMenuSheet
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.DevToolsPanel
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.DownloadsSheet
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.ExtensionPermissionAuditDialog
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.ExtensionsSheet
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.GeckoViewContainer
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.HistorySheet
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.InternalDeveloperPage
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.OverflowMenuSheet
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.ReaderModeView
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.SafeModalSheet
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.SessionPurgeDialog
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.SettingsScreen
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.SiteInfoSheet
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.SitePermissionDialog
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.TabGridSheet
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components.VpnSheet
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.vpn.EffectiveVpnState
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.vpn.WireGuardConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URI

private val AgniEmber = Color(0xFFD9531E)
private val AgniCrimson = Color(0xFF9E1B32)
private val AgniMaroon = Color(0xFF3D0A24)
private val AgniGoldLight = Color(0xFFFFF6D5)
private val AgniGold = Color(0xFFF2C45A)

private val AgniIconGradientBrush = Brush.linearGradient(
    colors = listOf(AgniGoldLight, AgniGold, AgniEmber)
)

private val AgniActiveGradientBrush = Brush.linearGradient(
    colors = listOf(AgniGold, AgniEmber, AgniCrimson)
)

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
    val hasCustomImage: Boolean,
    val grayscale: Boolean
)

@Composable
private fun AgniIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    grayscale: Boolean,
    fallbackTint: Color,
    enabled: Boolean = true,
    active: Boolean = false,
    size: Dp = 20.dp
) {
    if (grayscale) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = if (enabled) fallbackTint else fallbackTint.copy(alpha = 0.35f),
            modifier = Modifier.size(size)
        )
    } else {
        val brush = if (active) AgniActiveGradientBrush else AgniIconGradientBrush
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier
                .size(size)
                .graphicsLayer(alpha = if (enabled) 0.99f else 0.32f)
                .drawWithCache {
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush = brush, blendMode = BlendMode.SrcAtop)
                    }
                }
        )
    }
}

@Composable
private fun AgniToolbarButton(
    icon: ImageVector,
    contentDescription: String,
    chrome: ResolvedChromePalette,
    enabled: Boolean = true,
    active: Boolean = false,
    buttonSize: Dp = 38.dp,
    iconSize: Dp = 20.dp,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(buttonSize)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    when {
                        active && !chrome.grayscale -> AgniEmber.copy(alpha = 0.22f)
                        active -> chrome.iconTint.copy(alpha = 0.14f)
                        else -> Color.Transparent
                    }
                )
        ) {
            AgniIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                grayscale = chrome.grayscale,
                fallbackTint = chrome.iconTint,
                enabled = enabled,
                active = active,
                size = iconSize
            )
        }
    }
}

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
    onQuitApp: () -> Unit = {},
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
    val activeExtensionPopup by tabManager.extensionManager.activePopup.collectAsState()
    val installingSlugs by tabManager.extensionManager.installingSlugs.collectAsState()
    val isDevToolsOpen by tabManager.isDevToolsOpen.collectAsState()
    val dockMode by tabManager.devToolsDockMode.collectAsState()
    val devToolsFrontendUrl by tabManager.devToolsFrontendUrl.collectAsState()
    val devToolsReloadToken by tabManager.devToolsReloadToken.collectAsState()
    val readerArticle by tabManager.readerArticle.collectAsState()
    val zoomHudPercent by tabManager.zoomHudPercent.collectAsState()
    val homeRefreshToken by tabManager.homeRefreshToken.collectAsState()
    val systemVpn by tabManager.vpnManager.systemVpnActive.collectAsState()
    val orbotListening by tabManager.vpnManager.orbotListening.collectAsState()
    val siteRules by store.vpnSiteRules.collectAsState()
    val showDevToolsMenu = DeveloperGate.canShowDevToolsMenu(settings)
    val isDarkUi = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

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
            tabLineColor = fx.tabLine?.let { Color(it) } ?: AgniGold,
            toolbarBg = toolbarColor,
            toolbarText = toolbarTextColor,
            iconTint = iconColor,
            fieldBg = fieldColor,
            fieldText = fieldTextColor,
            fieldBorder = fieldBorderColor,
            hasCustomImage = headerBitmap != null,
            grayscale = settings.grayscaleMode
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
    var showSiteInfo by remember { mutableStateOf(false) }
    var devToolsSplitFraction by remember { mutableFloatStateOf(0.45f) }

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

    val isOnWebPage = activeTab != null && !DeveloperGate.isHomeUrl(activeTab.url)
    val shouldHandleBack =
        pendingContextMenu != null ||
            pendingSitePermission != null ||
            pendingAudit != null ||
            activeExtensionPopup != null ||
            showPurgeDialog ||
            showFindBar ||
            showSiteInfo ||
            showOverflow ||
            showVpnSheet ||
            showTabGrid ||
            showExtensions ||
            showBookmarks ||
            showHistory ||
            showDownloads ||
            showSettingsScreen ||
            isDevToolsOpen ||
            activeTab?.isReaderMode == true ||
            activeTab?.canGoBack == true ||
            isOnWebPage

    BackHandler(enabled = shouldHandleBack) {
        when {
            pendingContextMenu != null -> onDismissContextMenu()
            pendingSitePermission != null -> onDismissSitePermission()
            pendingAudit != null -> pendingAudit?.onDeny?.invoke()
            activeExtensionPopup != null -> tabManager.extensionManager.dismissPopup()
            showPurgeDialog -> showPurgeDialog = false
            showFindBar -> {
                showFindBar = false
                findQuery = ""
                tabManager.clearFind()
            }
            showSiteInfo -> showSiteInfo = false
            showOverflow -> showOverflow = false
            showVpnSheet -> showVpnSheet = false
            showTabGrid -> showTabGrid = false
            showExtensions -> showExtensions = false
            showBookmarks -> showBookmarks = false
            showHistory -> showHistory = false
            showDownloads -> showDownloads = false
            showSettingsScreen -> showSettingsScreen = false
            isDevToolsOpen -> tabManager.closeDevTools()
            activeTab?.isReaderMode == true || activeTab?.canGoBack == true || isOnWebPage -> tabManager.goBack()
        }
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
            onExportBackup = onExportBookmarks,
            onImportBackup = onImportBookmarks,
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

    val activeUrlForBar = activeTab?.url?.takeUnless { it == BrowserTabState.ABOUT_HOME }.orEmpty()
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
                        if (settings.tabletTabStripEnabled) {
                            TabletTabStrip(
                                tabs = tabs,
                                activeTabId = activeTabId,
                                chrome = chrome,
                                onSelect = { tabManager.switchToTab(it) },
                                onClose = { tabManager.closeTab(it) },
                                onNewTab = { tabManager.createTab(BrowserTabState.ABOUT_HOME, true) }
                            )
                        }
                        ResponsiveTabletToolbar(
                            activeTab = activeTab,
                            currentUrl = activeUrlForBar,
                            isBookmarked = isBookmarked,
                            isWebPage = isWebArticleCandidate,
                            isDevToolsOpen = isDevToolsOpen,
                            showDevToolsButton = showDevToolsMenu,
                            vpnActive = vpnActive,
                            chrome = chrome,
                            onSubmitUrl = { query -> tabManager.loadInput(query) },
                            onOpenSiteInfo = { showSiteInfo = true },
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

            val phoneToolbarContent: @Composable () -> Unit = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().background(chrome.toolbarBg).padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    AddressBarPill(
                        tabKey = activeTab?.id,
                        currentUrl = activeUrlForBar,
                        isSecure = activeTab?.isSecure == true,
                        isBookmarked = isBookmarked,
                        isWebPage = isWebArticleCandidate,
                        isReaderActive = readerArticle != null,
                        showBookmarkInside = false,
                        chrome = chrome,
                        onSubmit = { query -> tabManager.loadInput(query) },
                        onOpenSiteInfo = { showSiteInfo = true },
                        onToggleReader = { tabManager.toggleReaderMode() },
                        onToggleBookmark = {},
                        modifier = Modifier.weight(1f)
                    )
                    AgniToolbarButton(
                        icon = Icons.Rounded.VerifiedUser,
                        contentDescription = stringResource(R.string.vpn_title),
                        chrome = chrome,
                        active = vpnActive,
                        buttonSize = 36.dp,
                        iconSize = 20.dp,
                        onClick = { showVpnSheet = true }
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .border(
                                width = 1.8.dp,
                                brush = if (chrome.grayscale) SolidColor(chrome.iconTint) else AgniIconGradientBrush,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable { showTabGrid = true }
                    ) {
                        Text(
                            "${tabs.size}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (chrome.grayscale) chrome.iconTint else AgniGoldLight
                        )
                    }
                    AgniToolbarButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                        chrome = chrome,
                        buttonSize = 36.dp,
                        iconSize = 20.dp,
                        onClick = { showOverflow = true }
                    )
                }
            }
            if (!isTablet && settings.toolbarPosition == ToolbarPosition.TOP) {
                phoneToolbarContent()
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
                        Icon(Icons.Rounded.Close, stringResource(R.string.close))
                    }
                }
            }

            // Main content area + DevTools Split Pane / Full Sheet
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
                        activeTab != null && DeveloperGate.isInternalUrl(activeTab.url) -> InternalDeveloperPage(
                            route = DeveloperGate.canonicalInternalRoute(activeTab.url),
                            settings = settings,
                            openTabCount = tabs.size,
                            vpnBadgeText = vpnBadgeText,
                            extensionCount = extensions.size,
                            onUpdateSettings = { transform ->
                                store.updateSettings(transform)
                                onApplyPrivacySettings()
                            },
                            onOpenRoute = { url -> tabManager.loadInput(url) },
                            onToast = onToast,
                            modifier = mod
                        )
                        activeTab == null || DeveloperGate.isHomeUrl(activeTab.url) -> ShriradhakrishnaHomeDashboard(
                            modifier = mod,
                            refreshToken = homeRefreshToken,
                            isDarkUi = isDarkUi,
                            showQuickLinks = settings.showQuickLinks,
                            grayscale = settings.grayscaleMode,
                            wallpaperMode = settings.homepageWallpaperMode,
                            homePhotoBitmap = homePhotoBitmap,
                            homePhotoDisabled = settings.homePhotoDisabled,
                            homePhotoScale = settings.homePhotoScale,
                            homePhotoDimAlpha = settings.homePhotoDimAlpha,
                            homePhotoFilter = if (settings.homePhotoSyncGrayscale) grayscaleFilter else null,
                            onNavigate = { url -> tabManager.loadInput(url) },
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
                        frontendUrl = devToolsFrontendUrl,
                        reloadToken = devToolsReloadToken,
                        isOnWebPage = isWebArticleCandidate,
                        dockMode = dockMode,
                        onSetDockMode = { tabManager.setDevToolsDockMode(it) },
                        onReloadDesktop = { tabManager.reloadDesktopDevTools() },
                        modifier = dtMod
                    )
                }

                if (isDevToolsOpen) {
                    when (dockMode) {
                        DevToolsDockMode.FULL_SHEET -> devToolsPanelComposable(Modifier.fillMaxSize())
                        DevToolsDockMode.BOTTOM -> Column(modifier = Modifier.fillMaxSize()) {
                            activeContent(Modifier.weight(1f - devToolsSplitFraction).fillMaxWidth())
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .background(Brush.horizontalGradient(listOf(AgniEmber, AgniGold, AgniCrimson)))
                                    .pointerInput(Unit) { detectDragGestures { _, d -> devToolsSplitFraction = (devToolsSplitFraction - d.y / 1200f).coerceIn(0.24f, 0.78f) } }
                            )
                            devToolsPanelComposable(Modifier.weight(devToolsSplitFraction).fillMaxWidth())
                        }
                        DevToolsDockMode.SIDE -> Row(modifier = Modifier.fillMaxSize()) {
                            activeContent(Modifier.weight(1f - devToolsSplitFraction).fillMaxHeight())
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .fillMaxHeight()
                                    .background(Brush.verticalGradient(listOf(AgniEmber, AgniGold, AgniCrimson)))
                                    .pointerInput(Unit) { detectDragGestures { _, d -> devToolsSplitFraction = (devToolsSplitFraction - d.x / 1600f).coerceIn(0.26f, 0.72f) } }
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
            if (!isTablet && settings.toolbarPosition == ToolbarPosition.BOTTOM) {
                phoneToolbarContent()
            }
        }
    }

    if (showSiteInfo && activeTab != null) {
        SiteInfoSheet(
            url = activeTab.url,
            securityInfo = activeTab.siteSecurity,
            isDesktopMode = activeTab.isDesktopMode,
            etpEnabled = settings.trackingProtection != TrackingProtectionLevel.OFF,
            onCopyText = copyText,
            onClearSiteData = { host -> tabManager.clearSiteDataForHost(host) },
            onToggleEtp = {
                val next = if (settings.trackingProtection == TrackingProtectionLevel.OFF) {
                    TrackingProtectionLevel.STRICT
                } else TrackingProtectionLevel.OFF
                store.updateSettings { it.copy(trackingProtection = next) }
                onApplyPrivacySettings()
            },
            onToggleDesktop = { tabManager.toggleDesktopMode(activeTab.id) },
            onDismiss = { showSiteInfo = false }
        )
    }

    // Clean-room Material 3 Overflow Menu Sheet
    if (showOverflow) {
        OverflowMenuSheet(
            isWideScreen = isWideLandscape,
            activeTab = activeTab,
            isBookmarked = isBookmarked,
            profileName = settings.profileName,
            themeMode = settings.themeMode,
            grayscaleMode = settings.grayscaleMode,
            vpnBadgeText = vpnBadgeText,
            vpnActive = vpnActive,
            showDevTools = showDevToolsMenu,
            onDismiss = { showOverflow = false },
            onBack = { tabManager.goBack() },
            onForward = { tabManager.goForward() },
            onReloadOrStop = { if (activeTab?.isLoading == true) tabManager.stop() else tabManager.reload() },
            onBookmarkPage = {
                activeTab?.let {
                    if (store.isBookmarked(it.url)) bookmarks.firstOrNull { b -> b.url == it.url }?.let { b -> store.removeBookmark(b.id) }
                    else { store.addBookmark(it.title, it.url); onToast(bookmarkSavedText) }
                }
            },
            onOpenHistory = { showHistory = true },
            onOpenBookmarks = { showBookmarks = true },
            onOpenDownloads = { showDownloads = true },
            onOpenPasswords = { onToast("Passwords stay strictly local on-device — zero cloud sync") },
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
            onOpenLocalBackup = { onExportBookmarks() },
            onOpenImportBackup = { onImportBookmarks() },
            onOpenCustomizeHome = { showSettingsScreen = true },
            onOpenDevTools = { tabManager.openDevTools() },
            onCopyUrl = { activeTab?.url?.let(copyText) },
            onShareUrl = { activeTab?.url?.let(shareText) },
            onOpenSettings = { showSettingsScreen = true },
            onSessionPurge = { showPurgeDialog = true },
            onQuitApp = onQuitApp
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
            installingSlugs = installingSlugs,
            onInstallStoreAddon = { item -> tabManager.extensionManager.installStoreAddon(item) },
            onInstallFromUrl = { url -> scope.launch { tabManager.extensionManager.installFromAmoOrUrl(url) } },
            onPickLocalXpi = onPickLocalXpi,
            onPickLocalThemeXpi = onPickLocalThemeXpi,
            onBrowseExtensionStore = { tabManager.createTab(ExtensionStoreClient.getStoreWebUrl(), true) },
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
                tabManager.openExtensionPopup(id)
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

    activeExtensionPopup?.let { popup ->
        SafeModalSheet(onDismissRequest = { tabManager.extensionManager.dismissPopup() }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        popup.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { tabManager.extensionManager.dismissPopup() }) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.close))
                    }
                }
                GeckoViewContainer(
                    session = popup.session,
                    modifier = Modifier.fillMaxWidth().height(500.dp)
                )
            }
        }
    }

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
                    .clip(RoundedCornerShape(topStart = 11.dp, topEnd = 11.dp))
                    .background(if (selected) chrome.tabSelectedBg.copy(alpha = if (chrome.hasCustomImage) 0.92f else 1f) else chrome.tabInactiveBg)
                    .clickable { onSelect(tab.id) }
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .width(172.dp)
                            .height(2.5.dp)
                            .background(
                                if (chrome.grayscale) SolidColor(chrome.tabLineColor)
                                else Brush.horizontalGradient(listOf(AgniEmber, AgniGold, AgniCrimson))
                            )
                    )
                }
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
                        Icon(Icons.Rounded.Close, stringResource(R.string.close_tab), tint = textColor, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        AgniToolbarButton(
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.new_tab),
            chrome = chrome,
            buttonSize = 32.dp,
            iconSize = 18.dp,
            onClick = onNewTab
        )
    }
}

/**
 * Focus-isolated TextFieldValue address bar: typing never resets cursor to index 0.
 */
@Composable
private fun AddressBarPill(
    tabKey: String?,
    currentUrl: String,
    isSecure: Boolean,
    isBookmarked: Boolean,
    isWebPage: Boolean,
    isReaderActive: Boolean,
    showBookmarkInside: Boolean,
    chrome: ResolvedChromePalette,
    onSubmit: (String) -> Unit,
    onOpenSiteInfo: () -> Unit,
    onToggleReader: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    var fieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = currentUrl,
                selection = TextRange(currentUrl.length)
            )
        )
    }

    LaunchedEffect(tabKey, currentUrl, isFocused) {
        if (!isFocused && fieldValue.text != currentUrl) {
            fieldValue = TextFieldValue(
                text = currentUrl,
                selection = TextRange(currentUrl.length)
            )
        }
    }

    val pillBorderBrush = when {
        isFocused && !chrome.grayscale -> Brush.horizontalGradient(listOf(AgniEmber, AgniGold, AgniCrimson))
        isFocused -> SolidColor(chrome.iconTint)
        else -> SolidColor(chrome.fieldBorder)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(chrome.fieldBg.copy(alpha = if (chrome.hasCustomImage) 0.94f else 1f))
            .border(if (isFocused) 1.5.dp else 1.dp, pillBorderBrush, RoundedCornerShape(22.dp))
            .padding(start = 2.dp, end = 8.dp)
    ) {
        // Clickable >= 44dp Site Info / Lock / SSL Certificate trigger
        IconButton(
            onClick = { if (!isFocused && isWebPage) onOpenSiteInfo() },
            enabled = !isFocused && isWebPage,
            modifier = Modifier.size(44.dp)
        ) {
            AgniIcon(
                imageVector = when {
                    isFocused -> Icons.Rounded.Search
                    isSecure -> Icons.Rounded.Lock
                    else -> Icons.Rounded.Public
                },
                contentDescription = if (isWebPage) stringResource(R.string.site_info_title) else null,
                grayscale = chrome.grayscale,
                fallbackTint = if (isSecure) chrome.tabLineColor else chrome.fieldText.copy(alpha = 0.72f),
                active = isSecure || isFocused,
                size = 18.dp
            )
        }
        Spacer(Modifier.width(2.dp))
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.weight(1f)) {
            if (fieldValue.text.isEmpty()) {
                Text(
                    stringResource(R.string.search_or_enter_url),
                    color = chrome.fieldText.copy(alpha = 0.6f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = fieldValue,
                onValueChange = { updated -> fieldValue = updated },
                singleLine = true,
                textStyle = TextStyle(color = chrome.fieldText, fontSize = 14.sp),
                cursorBrush = SolidColor(if (chrome.grayscale) chrome.fieldText else AgniGold),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        val query = fieldValue.text.trim()
                        if (query.isNotEmpty()) {
                            focusManager.clearFocus()
                            onSubmit(query)
                        }
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        val gained = state.isFocused && !isFocused
                        isFocused = state.isFocused
                        if (gained) {
                            val len = fieldValue.text.length
                            fieldValue = fieldValue.copy(
                                selection = if (fieldValue.text.startsWith("http")) {
                                    TextRange(0, len)
                                } else {
                                    TextRange(len)
                                }
                            )
                        }
                    }
            )
        }
        if (isWebPage && !isFocused) {
            IconButton(onClick = onToggleReader, modifier = Modifier.size(32.dp)) {
                AgniIcon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = stringResource(R.string.reader_mode),
                    grayscale = chrome.grayscale,
                    fallbackTint = chrome.fieldText.copy(alpha = 0.75f),
                    active = isReaderActive,
                    size = 17.dp
                )
            }
        }
        if (fieldValue.text.isNotEmpty()) {
            IconButton(
                onClick = { fieldValue = TextFieldValue("") },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    Icons.Rounded.Close,
                    stringResource(R.string.close),
                    tint = chrome.fieldText.copy(alpha = 0.72f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (showBookmarkInside && !isFocused) {
            IconButton(onClick = onToggleBookmark, modifier = Modifier.size(32.dp)) {
                AgniIcon(
                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = stringResource(R.string.bookmark_page),
                    grayscale = chrome.grayscale,
                    fallbackTint = chrome.fieldText.copy(alpha = 0.78f),
                    active = isBookmarked,
                    size = 18.dp
                )
            }
        }
    }
}

@Composable
private fun ResponsiveTabletToolbar(
    activeTab: BrowserTabState?,
    currentUrl: String,
    isBookmarked: Boolean,
    isWebPage: Boolean,
    isDevToolsOpen: Boolean,
    showDevToolsButton: Boolean,
    vpnActive: Boolean,
    chrome: ResolvedChromePalette,
    onSubmitUrl: (String) -> Unit,
    onOpenSiteInfo: () -> Unit,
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

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            AgniToolbarButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                chrome = chrome,
                enabled = activeTab?.canGoBack == true,
                onClick = onBack
            )
            AgniToolbarButton(
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = stringResource(R.string.forward),
                chrome = chrome,
                enabled = activeTab?.canGoForward == true,
                onClick = onForward
            )
            AgniToolbarButton(
                icon = if (activeTab?.isLoading == true) Icons.Rounded.Close else Icons.Rounded.Refresh,
                contentDescription = stringResource(if (activeTab?.isLoading == true) R.string.stop else R.string.reload),
                chrome = chrome,
                onClick = onReloadOrStop
            )
            AgniToolbarButton(
                icon = Icons.Rounded.Home,
                contentDescription = stringResource(R.string.home),
                chrome = chrome,
                onClick = onHome
            )

            AddressBarPill(
                tabKey = activeTab?.id,
                currentUrl = currentUrl,
                isSecure = activeTab?.isSecure == true,
                isBookmarked = isBookmarked,
                isWebPage = isWebPage,
                isReaderActive = activeTab?.isReaderMode == true,
                showBookmarkInside = true,
                chrome = chrome,
                onSubmit = onSubmitUrl,
                onOpenSiteInfo = onOpenSiteInfo,
                onToggleReader = onToggleReader,
                onToggleBookmark = onToggleBookmark,
                modifier = Modifier.weight(1f).widthIn(min = 220.dp).padding(horizontal = 4.dp)
            )

            Box(contentAlignment = Alignment.Center) {
                AgniToolbarButton(
                    icon = Icons.Rounded.VerifiedUser,
                    contentDescription = stringResource(R.string.vpn_title),
                    chrome = chrome,
                    active = vpnActive,
                    onClick = onOpenVpn
                )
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
                AgniToolbarButton(
                    icon = Icons.Rounded.Bookmark,
                    contentDescription = stringResource(R.string.bookmarks),
                    chrome = chrome,
                    onClick = onOpenBookmarks
                )
                AgniToolbarButton(
                    icon = Icons.Rounded.Download,
                    contentDescription = stringResource(R.string.downloads),
                    chrome = chrome,
                    onClick = onOpenDownloads
                )
                if (showDevToolsButton) {
                    AgniToolbarButton(
                        icon = Icons.Rounded.Terminal,
                        contentDescription = stringResource(R.string.srk_devtools_title),
                        chrome = chrome,
                        active = isDevToolsOpen,
                        onClick = onToggleDevTools
                    )
                }
            }

            AgniToolbarButton(
                icon = Icons.Rounded.Extension,
                contentDescription = stringResource(R.string.extensions),
                chrome = chrome,
                onClick = onOpenExtensions
            )
            AgniToolbarButton(
                icon = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.more_options),
                chrome = chrome,
                onClick = onOpenOverflow
            )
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
        Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(56.dp))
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

private data class EcosystemShortcut(
    val title: String,
    val url: String,
    val iconRes: Int
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShriradhakrishnaHomeDashboard(
    modifier: Modifier = Modifier,
    refreshToken: Long,
    isDarkUi: Boolean,
    showQuickLinks: Boolean,
    grayscale: Boolean,
    wallpaperMode: HomepageWallpaperMode,
    homePhotoBitmap: ImageBitmap?,
    homePhotoDisabled: Boolean,
    homePhotoScale: HomepagePhotoScale,
    homePhotoDimAlpha: Float,
    homePhotoFilter: ColorFilter?,
    onNavigate: (String) -> Unit,
    onPickHomePhoto: () -> Unit,
    onLanguageChange: (String) -> Unit,
    currentLang: String
) {
    val focusManager = LocalFocusManager.current
    var homeQuery by remember(refreshToken) { mutableStateOf(TextFieldValue("")) }
    var showEcosystemStrip by remember { mutableStateOf(false) }

    val homeBg = when {
        grayscale && isDarkUi -> Color.Black
        grayscale -> Color.White
        isDarkUi -> Color(0xFF160E0A)
        else -> Color(0xFFFDF8F2)
    }

    val ecosystemApps = remember {
        listOf(
            EcosystemShortcut("Portal", "https://shriradhakrishnasharnam-informatics.github.io/", R.drawable.org_logo_dark),
            EcosystemShortcut("Panchangam", "https://shriradhakrishnasharnam-informatics.github.io/shriradhakrishna-panchangam/", R.drawable.eco_panchangam),
            EcosystemShortcut("Pratispardha", "https://shriradhakrishnasharnam-informatics.github.io/shriradhakrishna-pratispardha/", R.drawable.eco_pratispardha),
            EcosystemShortcut("Karyalaya", "https://shriradhakrishnasharnam-informatics.github.io/shriradhakrishna-karyalaya/", R.drawable.eco_karyalaya),
            EcosystemShortcut("Vittam", "https://shriradhakrishnasharnam-informatics.github.io/shriradhakrishna-vittam/", R.drawable.eco_vittam),
            EcosystemShortcut("Aarogyam", "https://shriradhakrishnasharnam-informatics.github.io/shriradhakrishna-aarogyam/", R.drawable.eco_aarogyam),
            EcosystemShortcut("Sanganaka", "https://shriradhakrishnasharnam-informatics.github.io/shriradhakrishna-sanganaka/", R.drawable.eco_sanganaka),
            EcosystemShortcut("Naam Jaap", "https://shriradhakrishnasharnam-informatics.github.io/shriradhakrishna-naam-jaap-sadhana/", R.drawable.eco_sadhana)
        )
    }

    val orgLogo = when {
        grayscale && isDarkUi -> R.drawable.org_logo_mono_dark
        grayscale -> R.drawable.org_logo_mono
        isDarkUi -> R.drawable.org_logo_dark
        else -> R.drawable.org_logo_light
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(homeBg)
            .verticalScroll(rememberScrollState())
            .padding(top = 26.dp, bottom = 0.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_shriradhakrishna_agni_logo),
                contentDescription = stringResource(R.string.app_name),
                colorFilter = if (grayscale) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
                modifier = Modifier
                    .size(96.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = CircleShape,
                        spotColor = if (grayscale) Color.Black else AgniEmber
                    )
                    .clip(CircleShape)
            )

            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(stringResource(R.string.engine_badge), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.new_tab_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))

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
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = homeQuery,
                onValueChange = { updated -> homeQuery = updated },
                placeholder = { Text(stringResource(R.string.search_or_enter_url)) },
                leadingIcon = {
                    AgniIcon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        grayscale = grayscale,
                        fallbackTint = MaterialTheme.colorScheme.primary,
                        size = 20.dp
                    )
                },
                trailingIcon = {
                    if (homeQuery.text.isNotEmpty()) {
                        IconButton(onClick = { homeQuery = TextFieldValue("") }) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.close), modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (grayscale) MaterialTheme.colorScheme.primary else AgniGold,
                    cursorColor = if (grayscale) MaterialTheme.colorScheme.primary else AgniGold
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        val q = homeQuery.text.trim()
                        if (q.isNotEmpty()) {
                            focusManager.clearFocus()
                            onNavigate(q)
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            )

            if (showQuickLinks) {
                Spacer(Modifier.height(20.dp))
                // Fixed clickable Shriradhakrishna Sarvam card pointing directly to /shriradhakrishna-sarvam/
                Surface(
                    onClick = {
                        focusManager.clearFocus()
                        onNavigate(BuildConfig.SARVAM_URL)
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    border = BorderStroke(
                        width = 1.dp,
                        brush = if (grayscale) SolidColor(MaterialTheme.colorScheme.outline)
                        else Brush.horizontalGradient(listOf(AgniEmber, AgniGold, AgniCrimson))
                    ),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.eco_sarvam),
                            contentDescription = "Shriradhakrishna Sarvam",
                            colorFilter = if (grayscale) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Shriradhakrishna Sarvam",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "shriradhakrishnasharnam-informatics.github.io/shriradhakrishna-sarvam",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        AgniIcon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open Shriradhakrishna Sarvam",
                            grayscale = grayscale,
                            fallbackTint = MaterialTheme.colorScheme.primary,
                            size = 20.dp
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { showEcosystemStrip = !showEcosystemStrip }) {
                    Text(
                        text = if (showEcosystemStrip) "▲ ${stringResource(R.string.ecosystem_strip_title)}"
                        else "▼ ${stringResource(R.string.ecosystem_strip_title)}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (showEcosystemStrip) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            ecosystemApps.forEach { item ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(82.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            focusManager.clearFocus()
                                            onNavigate(item.url)
                                        }
                                        .padding(6.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = if (item.title == "Portal") orgLogo else item.iconRes),
                                        contentDescription = item.title,
                                        colorFilter = if (grayscale) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = orgLogo),
                    contentDescription = "Shriradhakrishnasharnam Informatics",
                    modifier = Modifier.size(22.dp)
                )
                Text(stringResource(R.string.brand_initiative), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            TextButton(onClick = { onNavigate(BuildConfig.SOURCE_URL) }) {
                Text(stringResource(R.string.source_code_label), style = MaterialTheme.typography.labelMedium)
            }
        }

        // Seamless transparent Shriradhakrishna Sanctuary artwork (zero border, zero card clip, radial aura fading into #fdf8f2 / #160e0a)
        val showArtwork = wallpaperMode != HomepageWallpaperMode.MINIMAL && !homePhotoDisabled
        if (showArtwork) {
            Spacer(Modifier.height(8.dp))
            val auraCenter = when {
                grayscale -> Color.Transparent
                isDarkUi -> Color(0xFF593A1A).copy(alpha = 0.45f)
                else -> Color(0xFFFFF1CC).copy(alpha = 0.72f)
            }
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(auraCenter, homeBg),
                            radius = 720f
                        )
                    )
                    .combinedClickable(onClick = {}, onLongClick = onPickHomePhoto)
            ) {
                if (wallpaperMode == HomepageWallpaperMode.CUSTOM && homePhotoBitmap != null) {
                    Image(
                        bitmap = homePhotoBitmap,
                        contentDescription = stringResource(R.string.home_photo_title),
                        contentScale = if (homePhotoScale == HomepagePhotoScale.FIT) ContentScale.Fit else ContentScale.Crop,
                        colorFilter = homePhotoFilter,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.shriradhakrishna_transparent),
                        contentDescription = stringResource(R.string.home_photo_title),
                        contentScale = ContentScale.Fit,
                        colorFilter = homePhotoFilter,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 780.dp)
                    )
                }
                // Gentle bottom-edge alpha feather dissolving cleanly into homeBg
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, homeBg)
                            )
                        )
                )
                if (homePhotoDimAlpha > 0f) {
                    Box(modifier = Modifier.matchParentSize().background(Color.Black.copy(alpha = homePhotoDimAlpha)))
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .combinedClickable(onClick = {}, onLongClick = onPickHomePhoto)
            )
        }
    }
}
