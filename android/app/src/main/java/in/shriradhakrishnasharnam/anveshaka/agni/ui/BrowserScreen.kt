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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.SitePermissionPrompt
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.TabManager
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.ThemeMode
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.TrackingProtectionLevel
import `in`.shriradhakrishnasharnam.anveshaka.agni.themes.AgniFirefoxTheme
import `in`.shriradhakrishnasharnam.anveshaka.agni.themes.FirefoxThemeManager
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.BookmarksSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.ContextMenuSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.DownloadsSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.ExtensionPermissionAuditDialog
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.ExtensionsSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.GeckoViewContainer
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.SessionPurgeDialog
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.SettingsSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.SitePermissionDialog
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.TabGridSheet
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriCream
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriGold
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriMagenta
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriSaffron
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.theme.ShriVermilion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val popupBg: Color,
    val popupText: Color,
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

    val tabs by tabManager.tabs.collectAsState()
    val activeTabId by tabManager.activeTabId.collectAsState()
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
    val settings by store.settings.collectAsState()
    val bookmarks by store.bookmarks.collectAsState()
    val downloads by store.downloads.collectAsState()
    val extensions by tabManager.extensionManager.extensions.collectAsState()
    val extStatus by tabManager.extensionManager.statusMessage.collectAsState()
    val pendingAudit by tabManager.extensionManager.pendingAudit.collectAsState()
    val isDevToolsOpen by tabManager.isDevToolsOpen.collectAsState()
    val dockMode by tabManager.devToolsDockMode.collectAsState()

    // Decode custom tab-bar image or Firefox theme banner asynchronously off the UI thread (OOM-safe)
    val effectiveImagePath = settings.tabBarBgImagePath
        ?: activeFirefoxTheme.themeFrameImagePath
        ?: activeFirefoxTheme.additionalBackgroundPaths.firstOrNull()
    val imageCacheKey = "${effectiveImagePath.orEmpty()}_${settings.tabBarBgVersion}_${activeFirefoxTheme.versionStamp}"
    var headerBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(imageCacheKey) {
        headerBitmap = if (effectiveImagePath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                FirefoxThemeManager.decodeSampledBitmap(effectiveImagePath, 1920, 720)?.asImageBitmap()
            }
        }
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
        val popupColor = fx.popup?.let { Color(it) } ?: colorScheme.surface
        val popupTextColor = fx.popupText?.let { Color(it) }
            ?: Color(FirefoxThemeManager.blendContrastFallback(popupColor.toArgb()))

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
            popupBg = popupColor,
            popupText = popupTextColor,
            hasCustomImage = headerBitmap != null
        )
    }

    // Automatically paint system status bar contrast from active tab-bar / frame luminance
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
    var showDownloads by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showOverflow by remember { mutableStateOf(false) }
    var showPurgeDialog by remember { mutableStateOf(false) }
    var devToolsSplitFraction by remember { mutableFloatStateOf(0.40f) }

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

    val isBookmarked = activeTab != null && store.isBookmarked(activeTab.url)
    val dimAlpha = settings.tabBarBgDimAlpha.coerceIn(0f, 0.85f)
    val alignmentHint = activeFirefoxTheme.additionalBackgroundAlignments.firstOrNull().orEmpty().lowercase()
    val bannerAlignment = when {
        alignmentHint.contains("top") -> Alignment.TopCenter
        alignmentHint.contains("bottom") -> Alignment.BottomCenter
        else -> Alignment.Center
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Safe Mode indicator banner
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
                    TextButton(
                        onClick = onRestartNormalMode,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            stringResource(R.string.exit_safe_mode),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Tablet top horizontal tab strip + responsive toolbar (with Firefox Theme + custom image)
            if (isTablet) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(chrome.frameBg)
                ) {
                    val bmp = headerBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            alignment = bannerAlignment,
                            contentScale = ContentScale.Crop,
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
                            onNewTab = {
                                runCatching { tabManager.createTab(BrowserTabState.ABOUT_HOME, true) }
                                    .onFailure { onToast("$actionErrPrefix: ${it.message}") }
                            }
                        )
                        ResponsiveTabletToolbar(
                            activeTab = activeTab,
                            addressInput = addressInput,
                            isBookmarked = isBookmarked,
                            isDevToolsOpen = isDevToolsOpen,
                            trackingProtection = settings.trackingProtection,
                            themeMode = settings.themeMode,
                            chrome = chrome,
                            onAddressChange = { addressInput = it },
                            onSubmitUrl = {
                                runCatching { tabManager.loadInput(addressInput) }
                                    .onFailure { onToast("$actionErrPrefix: ${it.message}") }
                            },
                            onBack = { runCatching { tabManager.goBack() } },
                            onForward = { runCatching { tabManager.goForward() } },
                            onReloadOrStop = {
                                runCatching {
                                    if (activeTab?.isLoading == true) tabManager.stop() else tabManager.reload()
                                }
                            },
                            onHome = { runCatching { tabManager.loadInput(BrowserTabState.ABOUT_HOME) } },
                            onToggleBookmark = {
                                runCatching {
                                    activeTab?.let {
                                        if (store.isBookmarked(it.url)) {
                                            bookmarks.firstOrNull { b -> b.url == it.url }?.let { b -> store.removeBookmark(b.id) }
                                        } else {
                                            store.addBookmark(it.title, it.url)
                                            onToast(bookmarkSavedText)
                                        }
                                    }
                                }.onFailure { onToast("$actionErrPrefix: ${it.message}") }
                            },
                            onToggleDesktop = { tabManager.toggleDesktopMode() },
                            onToggleReader = { tabManager.toggleReaderMode() },
                            onToggleGrayscale = { tabManager.toggleGrayscale() },
                            onToggleDarkLight = {
                                val next = when (settings.themeMode) {
                                    ThemeMode.DARK -> ThemeMode.LIGHT
                                    else -> ThemeMode.DARK
                                }
                                store.updateSettings { it.copy(themeMode = next) }
                            },
                            onZoomOut = { tabManager.adjustZoom(-15) },
                            onZoomIn = { tabManager.adjustZoom(+15) },
                            onZoomReset = { tabManager.adjustZoom(0) },
                            onToggleFind = { showFindBar = !showFindBar },
                            onOpenExtensions = {
                                tabManager.refreshExtensionsSafe()
                                extensionsInitialTab = 0
                                showExtensions = true
                            },
                            onOpenThemes = {
                                tabManager.refreshExtensionsSafe()
                                extensionsInitialTab = 1
                                showExtensions = true
                            },
                            onToggleDevTools = {
                                runCatching {
                                    if (isDevToolsOpen) tabManager.closeDevTools()
                                    else tabManager.openDevTools(isTablet = true)
                                }.onFailure { onToast("$actionErrPrefix: ${it.message}") }
                            },
                            onSessionPurge = { showPurgeDialog = true },
                            onOpenBookmarks = { showBookmarks = true },
                            onOpenDownloads = { showDownloads = true },
                            onOpenSettings = { showSettings = true },
                            onCopyUrl = { activeTab?.url?.let(copyText) },
                            onShareUrl = { activeTab?.url?.let(shareText) }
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

            if (activeTab?.isDevToolsTab == true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(stringResource(R.string.devtools), fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { tabManager.backFromDevToolsTab() }) {
                        Text(stringResource(R.string.devtools_back_to_page))
                    }
                }
            }

            if (showFindBar) {
                FindInPageBar(
                    query = findQuery,
                    onQueryChange = {
                        findQuery = it
                        tabManager.findInPage(it, forward = true)
                    },
                    onPrev = { tabManager.findInPage(findQuery, forward = false) },
                    onNext = { tabManager.findInPage(findQuery, forward = true) },
                    onClose = {
                        showFindBar = false
                        findQuery = ""
                        tabManager.clearFind()
                    }
                )
            }

            // Main content area (+ Resizable Split-Screen DevTools on tablets)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val activeContent: @Composable (Modifier) -> Unit = { mod ->
                    when {
                        activeTab?.crashed == true -> {
                            TabCrashedRecoveryView(
                                modifier = mod,
                                onReload = { tabManager.recoverCrashedTab(activeTab.id) },
                                onGoHome = { tabManager.loadInput(BrowserTabState.ABOUT_HOME) }
                            )
                        }
                        activeTab == null || activeTab.url == BrowserTabState.ABOUT_HOME -> {
                            ShriHomeDashboard(
                                modifier = mod,
                                onNavigate = { url -> tabManager.loadInput(url) },
                                onOpenExtensions = {
                                    tabManager.refreshExtensionsSafe()
                                    extensionsInitialTab = 0
                                    showExtensions = true
                                },
                                onOpenThemes = {
                                    tabManager.refreshExtensionsSafe()
                                    extensionsInitialTab = 1
                                    showExtensions = true
                                },
                                onOpenDevTools = { tabManager.openDevTools(isTablet = isTablet) },
                                onLanguageChange = onLanguageChange,
                                currentLang = settings.languageTag
                            )
                        }
                        else -> {
                            GeckoViewContainer(
                                session = tabManager.getSession(activeTab.id),
                                modifier = mod
                            )
                        }
                    }
                }

                if (isTablet && isDevToolsOpen) {
                    if (dockMode == DevToolsDockMode.BOTTOM) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            activeContent(Modifier.weight(1f - devToolsSplitFraction).fillMaxWidth())
                            SplitHandleHorizontal(
                                onDrag = { deltaPx ->
                                    devToolsSplitFraction = (devToolsSplitFraction - deltaPx / 1200f).coerceIn(0.22f, 0.72f)
                                },
                                onToggleDock = { tabManager.toggleDevToolsDockMode() },
                                onClose = { tabManager.closeDevTools() }
                            )
                            GeckoViewContainer(
                                session = tabManager.getDevToolsSession(),
                                modifier = Modifier.weight(devToolsSplitFraction).fillMaxWidth()
                            )
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxSize()) {
                            activeContent(Modifier.weight(1f - devToolsSplitFraction).fillMaxHeight())
                            SplitHandleVertical(
                                onDrag = { deltaPx ->
                                    devToolsSplitFraction = (devToolsSplitFraction - deltaPx / 1600f).coerceIn(0.24f, 0.70f)
                                },
                                onToggleDock = { tabManager.toggleDevToolsDockMode() },
                                onClose = { tabManager.closeDevTools() }
                            )
                            GeckoViewContainer(
                                session = tabManager.getDevToolsSession(),
                                modifier = Modifier.weight(devToolsSplitFraction).fillMaxHeight()
                            )
                        }
                    }
                } else {
                    activeContent(Modifier.fillMaxSize())
                }
            }

            // Phone thumb-friendly bottom address bar + tab counter + overflow menu
            if (!isTablet) {
                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(chrome.toolbarBg)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    AddressBarPill(
                        value = addressInput,
                        isSecure = activeTab?.isSecure == true,
                        isBookmarked = isBookmarked,
                        showBookmarkInside = false,
                        chrome = chrome,
                        onValueChange = { addressInput = it },
                        onSubmit = { tabManager.loadInput(addressInput) },
                        onToggleBookmark = {},
                        modifier = Modifier.weight(1f)
                    )

                    // Tab switcher badge
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(2.dp, chrome.iconTint, RoundedCornerShape(8.dp))
                            .clickable { showTabGrid = true }
                    ) {
                        Text("${tabs.size}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = chrome.iconTint)
                    }

                    Box {
                        IconButton(onClick = { showOverflow = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.more_options), tint = chrome.iconTint)
                        }
                        DropdownMenu(
                            expanded = showOverflow,
                            onDismissRequest = { showOverflow = false },
                            modifier = Modifier.background(chrome.popupBg)
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.back), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = chrome.popupText) },
                                enabled = activeTab?.canGoBack == true,
                                onClick = { showOverflow = false; tabManager.goBack() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.forward), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = chrome.popupText) },
                                enabled = activeTab?.canGoForward == true,
                                onClick = { showOverflow = false; tabManager.goForward() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(if (activeTab?.isLoading == true) R.string.stop else R.string.reload), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.Refresh, null, tint = chrome.popupText) },
                                onClick = {
                                    showOverflow = false
                                    if (activeTab?.isLoading == true) tabManager.stop() else tabManager.reload()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.new_tab), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.Add, null, tint = chrome.popupText) },
                                onClick = { showOverflow = false; tabManager.createTab(BrowserTabState.ABOUT_HOME, true) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.extensions), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.Extension, null, tint = chrome.popupText) },
                                onClick = {
                                    showOverflow = false
                                    tabManager.refreshExtensionsSafe()
                                    extensionsInitialTab = 0
                                    showExtensions = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.themes_and_tab_bar), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.Palette, null, tint = chrome.popupText) },
                                onClick = {
                                    showOverflow = false
                                    tabManager.refreshExtensionsSafe()
                                    extensionsInitialTab = 1
                                    showExtensions = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.devtools), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.Code, null, tint = chrome.popupText) },
                                onClick = { showOverflow = false; tabManager.openDevTools(isTablet = false) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(if (activeTab?.isDesktopMode == true) R.string.mobile_mode else R.string.desktop_mode), color = chrome.popupText) },
                                leadingIcon = { Icon(if (activeTab?.isDesktopMode == true) Icons.Outlined.PhoneAndroid else Icons.Outlined.DesktopWindows, null, tint = chrome.popupText) },
                                onClick = { showOverflow = false; tabManager.toggleDesktopMode() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.find_in_page), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.FindInPage, null, tint = chrome.popupText) },
                                onClick = { showOverflow = false; showFindBar = true }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.reader_mode), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.MenuBook, null, tint = chrome.popupText) },
                                onClick = { showOverflow = false; tabManager.toggleReaderMode() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.grayscale_mode), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.Contrast, null, tint = chrome.popupText) },
                                onClick = { showOverflow = false; tabManager.toggleGrayscale() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.bookmarks), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.Bookmark, null, tint = chrome.popupText) },
                                onClick = { showOverflow = false; showBookmarks = true }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.downloads), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.Download, null, tint = chrome.popupText) },
                                onClick = { showOverflow = false; showDownloads = true }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.share_url), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.Share, null, tint = chrome.popupText) },
                                onClick = {
                                    showOverflow = false
                                    activeTab?.url?.let(shareText)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.copy_url), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.Lock, null, tint = chrome.popupText) },
                                onClick = {
                                    showOverflow = false
                                    activeTab?.url?.let(copyText)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.session_purge), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { showOverflow = false; showPurgeDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings), color = chrome.popupText) },
                                leadingIcon = { Icon(Icons.Outlined.Settings, null, tint = chrome.popupText) },
                                onClick = { showOverflow = false; showSettings = true }
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal sheets & dialogs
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
            onBrowseFirefoxThemes = {
                tabManager.createTab("https://addons.mozilla.org/en-US/firefox/themes/", switchTo = true)
            },
            onApplyTheme = onApplyTheme,
            onDeleteTheme = onDeleteTheme,
            onResetTheme = onResetTheme,
            onPickTabBarImage = onPickTabBarImage,
            onResetTabBarImage = onResetTabBarImage,
            onDimAlphaChange = { v -> store.updateSettings { it.copy(tabBarBgDimAlpha = v) } },
            onToggleEnabled = { id, en -> tabManager.extensionManager.setEnabled(id, en) },
            onOpenPopup = { id ->
                tabManager.extensionManager.openPopup(id)
                showExtensions = false
                tabManager.createTab("moz-extension://$id/popup.html", switchTo = true)
            },
            onOpenOptions = { id ->
                tabManager.extensionManager.openOptions(id)
                showExtensions = false
            },
            onUninstall = { id -> tabManager.extensionManager.uninstall(id) },
            onDismiss = { showExtensions = false }
        )
    }

    if (showBookmarks) {
        BookmarksSheet(
            bookmarks = bookmarks,
            currentTitle = activeTab?.title.orEmpty(),
            currentUrl = activeTab?.url.orEmpty(),
            onAddCurrent = { t, u ->
                store.addBookmark(t, u)
                onToast(bookmarkSavedText)
            },
            onOpenUrl = { url -> tabManager.loadInput(url) },
            onRemove = { id -> store.removeBookmark(id) },
            onExportJson = onExportBookmarks,
            onImportJson = onImportBookmarks,
            onDismiss = { showBookmarks = false }
        )
    }

    if (showDownloads) {
        DownloadsSheet(
            downloads = downloads,
            onRemove = { id -> store.removeDownload(id) },
            onDismiss = { showDownloads = false }
        )
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            bridgePort = tabManager.getBridgePortSafe(),
            onUpdateSettings = { transform ->
                store.updateSettings(transform)
                onApplyPrivacySettings()
            },
            onLanguageChange = onLanguageChange,
            onOpenThemesSheet = {
                tabManager.refreshExtensionsSafe()
                extensionsInitialTab = 1
                showExtensions = true
            },
            onPickTabBarImage = onPickTabBarImage,
            onResetTabBarImage = onResetTabBarImage,
            onOpenUrl = { url -> tabManager.createTab(url, switchTo = true) },
            onSessionPurge = { showPurgeDialog = true },
            onToast = onToast,
            onDismiss = { showSettings = false }
        )
    }

    pendingContextMenu?.let { target ->
        ContextMenuSheet(
            target = target,
            onSaveImage = { url ->
                tabManager.saveMediaFromContextMenu(
                    rawUrl = url,
                    isImage = true,
                    pageUrl = target.pageUrl ?: activeTab?.url,
                    savedPrefix = savedPrefix,
                    failedPrefix = saveFailPrefix
                )
            },
            onSaveMedia = { url ->
                tabManager.saveMediaFromContextMenu(
                    rawUrl = url,
                    isImage = false,
                    pageUrl = target.pageUrl ?: activeTab?.url,
                    savedPrefix = savedPrefix,
                    failedPrefix = saveFailPrefix
                )
            },
            onOpenInNewTab = { url -> tabManager.createTab(url, switchTo = true) },
            onOpenInBackgroundTab = { url -> tabManager.openInBackgroundTab(url) },
            onCopyUrl = copyText,
            onShareUrl = shareText,
            onDismiss = onDismissContextMenu
        )
    }

    pendingAudit?.let { req -> ExtensionPermissionAuditDialog(req) }
    pendingSitePermission?.let { prompt -> SitePermissionDialog(prompt, onDismissSitePermission) }

    if (showPurgeDialog) {
        SessionPurgeDialog(
            onConfirm = { tabManager.nuclearSessionPurge(purgeDoneText) },
            onDismiss = { showPurgeDialog = false }
        )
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
                    .background(
                        when {
                            selected -> chrome.tabSelectedBg.copy(alpha = if (chrome.hasCustomImage) 0.92f else 1f)
                            else -> chrome.tabInactiveBg
                        }
                    )
                    .clickable { onSelect(tab.id) }
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .width(172.dp)
                            .height(2.5.dp)
                            .background(chrome.tabLineColor)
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
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.close_tab),
                            tint = textColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
        IconButton(onClick = onNewTab, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Outlined.Add,
                contentDescription = stringResource(R.string.new_tab),
                tint = if (chrome.hasCustomImage) Color.White else chrome.iconTint
            )
        }
    }
}

@Composable
private fun AddressBarPill(
    value: String,
    isSecure: Boolean,
    isBookmarked: Boolean,
    showBookmarkInside: Boolean,
    chrome: ResolvedChromePalette,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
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
            imageVector = if (isSecure) Icons.Outlined.Lock else Icons.Outlined.Public,
            contentDescription = null,
            tint = if (isSecure) chrome.tabLineColor else chrome.fieldText.copy(alpha = 0.72f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.weight(1f)
        ) {
            if (value.isEmpty()) {
                Text(
                    stringResource(R.string.search_or_enter_url),
                    color = chrome.fieldText.copy(alpha = 0.6f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = chrome.fieldText,
                    fontSize = 14.sp
                ),
                cursorBrush = SolidColor(chrome.fieldText),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            IconButton(
                onClick = { onValueChange("") },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = chrome.fieldText.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (showBookmarkInside) {
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(R.string.bookmark_page),
                    tint = if (isBookmarked) chrome.tabLineColor else chrome.fieldText.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Responsive tablet toolbar:
 * - Portrait & narrow split-screen (<840dp): compact essential row (Back, Forward, Reload, Home,
 *   wide Address Pill >= 220dp, Extensions/Themes puzzle, Overflow menu) — URL bar NEVER crushes!
 * - Wide landscape (>=840dp): adds Bookmark, Downloads, Reader Mode, and DevTools icons inline.
 */
@Composable
private fun ResponsiveTabletToolbar(
    activeTab: BrowserTabState?,
    addressInput: String,
    isBookmarked: Boolean,
    isDevToolsOpen: Boolean,
    trackingProtection: TrackingProtectionLevel,
    themeMode: ThemeMode,
    chrome: ResolvedChromePalette,
    onAddressChange: (String) -> Unit,
    onSubmitUrl: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onHome: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDesktop: () -> Unit,
    onToggleReader: () -> Unit,
    onToggleGrayscale: () -> Unit,
    onToggleDarkLight: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomReset: () -> Unit,
    onToggleFind: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenThemes: () -> Unit,
    onToggleDevTools: () -> Unit,
    onSessionPurge: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onCopyUrl: () -> Unit,
    onShareUrl: () -> Unit
) {
    var showOverflow by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (chrome.hasCustomImage) chrome.toolbarBg.copy(alpha = 0.72f)
                else chrome.toolbarBg
            )
    ) {
        val isWideLandscape = maxWidth >= 840.dp
        val navBtnSize = 40.dp

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            IconButton(onClick = onBack, enabled = activeTab?.canGoBack == true, modifier = Modifier.size(navBtnSize)) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    stringResource(R.string.back),
                    tint = if (activeTab?.canGoBack == true) chrome.iconTint else chrome.iconTint.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onForward, enabled = activeTab?.canGoForward == true, modifier = Modifier.size(navBtnSize)) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowForward,
                    stringResource(R.string.forward),
                    tint = if (activeTab?.canGoForward == true) chrome.iconTint else chrome.iconTint.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onReloadOrStop, modifier = Modifier.size(navBtnSize)) {
                Icon(
                    if (activeTab?.isLoading == true) Icons.Outlined.Close else Icons.Outlined.Refresh,
                    stringResource(if (activeTab?.isLoading == true) R.string.stop else R.string.reload),
                    tint = chrome.iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onHome, modifier = Modifier.size(navBtnSize)) {
                Icon(Icons.Outlined.Home, stringResource(R.string.home), tint = chrome.iconTint, modifier = Modifier.size(20.dp))
            }

            AddressBarPill(
                value = addressInput,
                isSecure = activeTab?.isSecure == true,
                isBookmarked = isBookmarked,
                showBookmarkInside = true,
                chrome = chrome,
                onValueChange = onAddressChange,
                onSubmit = onSubmitUrl,
                onToggleBookmark = onToggleBookmark,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 220.dp)
                    .padding(horizontal = 4.dp)
            )

            // Extra inline icons ONLY on wide landscape screens (>= 840dp)
            if (isWideLandscape) {
                IconButton(onClick = onToggleReader, modifier = Modifier.size(navBtnSize)) {
                    Icon(
                        Icons.Outlined.MenuBook,
                        stringResource(R.string.reader_mode),
                        tint = if (activeTab?.isReaderMode == true) chrome.tabLineColor else chrome.iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onOpenBookmarks, modifier = Modifier.size(navBtnSize)) {
                    Icon(Icons.Outlined.Bookmark, stringResource(R.string.bookmarks), tint = chrome.iconTint, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onOpenDownloads, modifier = Modifier.size(navBtnSize)) {
                    Icon(Icons.Outlined.Download, stringResource(R.string.downloads), tint = chrome.iconTint, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onToggleDevTools, modifier = Modifier.size(navBtnSize)) {
                    Icon(
                        Icons.Outlined.Code,
                        stringResource(R.string.devtools),
                        tint = if (isDevToolsOpen) chrome.tabLineColor else chrome.iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(onClick = onOpenExtensions, modifier = Modifier.size(navBtnSize)) {
                Icon(Icons.Outlined.Extension, stringResource(R.string.extensions), tint = chrome.iconTint, modifier = Modifier.size(20.dp))
            }

            Box {
                IconButton(onClick = { showOverflow = true }, modifier = Modifier.size(navBtnSize)) {
                    Icon(Icons.Outlined.MoreVert, stringResource(R.string.more_options), tint = chrome.iconTint, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(
                    expanded = showOverflow,
                    onDismissRequest = { showOverflow = false },
                    modifier = Modifier.background(chrome.popupBg)
                ) {
                    val etpLabel = when (trackingProtection) {
                        TrackingProtectionLevel.STRICT -> stringResource(R.string.etp_strict)
                        TrackingProtectionLevel.STANDARD -> stringResource(R.string.etp_standard)
                        TrackingProtectionLevel.OFF -> stringResource(R.string.etp_off)
                    }
                    DropdownMenuItem(
                        text = { Text("${stringResource(R.string.tracking_shield_short)}: $etpLabel", color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.Security, null, tint = chrome.tabLineColor) },
                        onClick = { showOverflow = false; onOpenSettings() }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(if (activeTab?.isDesktopMode == true) R.string.mobile_mode else R.string.desktop_mode), color = chrome.popupText) },
                        leadingIcon = { Icon(if (activeTab?.isDesktopMode == true) Icons.Outlined.PhoneAndroid else Icons.Outlined.DesktopWindows, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onToggleDesktop() }
                    )
                    DropdownMenuItem(
                        text = { Text("${stringResource(R.string.zoom_in)} (+)", color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.ZoomIn, null, tint = chrome.popupText) },
                        onClick = { onZoomIn() }
                    )
                    DropdownMenuItem(
                        text = { Text("${stringResource(R.string.zoom_out)} (−) [${activeTab?.zoomPercent ?: 100}%]", color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.ZoomOut, null, tint = chrome.popupText) },
                        onClick = { onZoomOut() }
                    )
                    if ((activeTab?.zoomPercent ?: 100) != 100) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.zoom_reset), color = chrome.popupText) },
                            leadingIcon = { Icon(Icons.Outlined.Refresh, null, tint = chrome.popupText) },
                            onClick = { onZoomReset() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.find_in_page), color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.FindInPage, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onToggleFind() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.reader_mode), color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.MenuBook, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onToggleReader() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(if (themeMode == ThemeMode.DARK) R.string.theme_light else R.string.theme_dark), color = chrome.popupText) },
                        leadingIcon = { Icon(if (themeMode == ThemeMode.DARK) Icons.Outlined.LightMode else Icons.Outlined.DarkMode, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onToggleDarkLight() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.grayscale_mode), color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.Contrast, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onToggleGrayscale() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.devtools), color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.Code, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onToggleDevTools() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.bookmarks), color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.Bookmark, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onOpenBookmarks() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.downloads), color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.Download, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onOpenDownloads() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.themes_and_tab_bar), color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.Palette, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onOpenThemes() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.copy_url), color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.Lock, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onCopyUrl() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.share_url), color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.Share, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onShareUrl() }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.session_purge), color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { showOverflow = false; onSessionPurge() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.settings), color = chrome.popupText) },
                        leadingIcon = { Icon(Icons.Outlined.Settings, null, tint = chrome.popupText) },
                        onClick = { showOverflow = false; onOpenSettings() }
                    )
                }
            }
        }
    }
}

@Composable
private fun TabCrashedRecoveryView(
    modifier: Modifier = Modifier,
    onReload: () -> Unit,
    onGoHome: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(28.dp)
    ) {
        Icon(
            Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.tab_crashed_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.tab_crashed_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onReload) { Text(stringResource(R.string.reload)) }
            OutlinedButton(onClick = onGoHome) { Text(stringResource(R.string.home)) }
        }
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.find_placeholder)) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onPrev) { Text("↑") }
        TextButton(onClick = onNext) { Text("↓") }
        IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, stringResource(R.string.close)) }
    }
}

@Composable
private fun SplitHandleHorizontal(
    onDrag: (Float) -> Unit,
    onToggleDock: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .pointerInput(Unit) {
                detectDragGestures { _, dragAmount -> onDrag(dragAmount.y) }
            }
            .padding(horizontal = 10.dp)
    ) {
        Text(stringResource(R.string.devtools), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Row {
            IconButton(onClick = onToggleDock, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Outlined.VerticalSplit, stringResource(R.string.devtools_dock_side), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Outlined.Close, stringResource(R.string.devtools_close), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SplitHandleVertical(
    onDrag: (Float) -> Unit,
    onToggleDock: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxHeight()
            .width(30.dp)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .pointerInput(Unit) {
                detectDragGestures { _, dragAmount -> onDrag(dragAmount.x) }
            }
            .padding(vertical = 8.dp)
    ) {
        IconButton(onClick = onToggleDock, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Outlined.VerticalSplit, stringResource(R.string.devtools_dock_bottom), modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Outlined.Close, stringResource(R.string.devtools_close), modifier = Modifier.size(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShriHomeDashboard(
    modifier: Modifier = Modifier,
    onNavigate: (String) -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenDevTools: () -> Unit,
    onLanguageChange: (String) -> Unit,
    currentLang: String
) {
    var homeQuery by remember { mutableStateOf("") }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        // Brand emblem badge matching docs/favicon.svg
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
        Text(
            stringResource(R.string.engine_badge),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.new_tab_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))

        // 1-tap Trilingual Switcher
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
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
        )

        Spacer(Modifier.height(22.dp))
        Text(stringResource(R.string.quick_links), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            QuickLinkCard("Firefox Add-ons", "addons.mozilla.org") {
                onNavigate("https://addons.mozilla.org/en-US/android/")
            }
            QuickLinkCard(stringResource(R.string.themes_tab_label), "Firefox .xpi Themes") {
                onOpenThemes()
            }
            QuickLinkCard("DuckDuckGo", "duckduckgo.com") {
                onNavigate("https://duckduckgo.com/")
            }
            QuickLinkCard("Startpage", "startpage.com") {
                onNavigate("https://www.startpage.com/")
            }
            QuickLinkCard("Wikipedia", "wikipedia.org") {
                onNavigate("https://en.wikipedia.org/")
            }
            QuickLinkCard("Shri Portal", "shriradhakrishnasharnam") {
                onNavigate(BuildConfig.OFFICIAL_PORTAL)
            }
            QuickLinkCard(stringResource(R.string.extensions), ".xpi Manager") {
                onOpenExtensions()
            }
            QuickLinkCard(stringResource(R.string.devtools), "CDP + Firefox") {
                onOpenDevTools()
            }
        }

        Spacer(Modifier.height(32.dp))
        Text(
            stringResource(R.string.brand_initiative),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        TextButton(onClick = { onNavigate(BuildConfig.SOURCE_URL) }) {
            Text(stringResource(R.string.source_code_label), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun QuickLinkCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .widthIn(min = 156.dp, max = 210.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
