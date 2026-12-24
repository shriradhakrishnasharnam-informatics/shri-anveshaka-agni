/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import `in`.shriradhakrishnasharnam.anveshaka.agni.BuildConfig
import `in`.shriradhakrishnasharnam.anveshaka.agni.R
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.BrowserSettings
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.BrowserStore
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.BrowserTabState
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.DevToolsDockMode
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.SitePermissionPrompt
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.TabManager
import `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components.BookmarksSheet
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
import kotlinx.coroutines.launch

@Composable
fun BrowserScreen(
    store: BrowserStore,
    tabManager: TabManager,
    pendingSitePermission: SitePermissionPrompt?,
    onDismissSitePermission: () -> Unit,
    onPickLocalXpi: () -> Unit,
    onPickTabBarImage: () -> Unit,
    onResetTabBarImage: () -> Unit,
    onExportBookmarks: () -> Unit,
    onImportBookmarks: () -> Unit,
    onApplyPrivacySettings: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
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

    val tabBarBitmap: ImageBitmap? = remember(settings.tabBarBgImagePath, settings.tabBarBgVersion) {
        val path = settings.tabBarBgImagePath
        if (path.isNullOrBlank()) null
        else runCatching {
            val file = File(path)
            if (file.exists() && file.canRead()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            else null
        }.getOrNull()
    }

    var addressInput by remember { mutableStateOf("") }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var showTabGrid by remember { mutableStateOf(false) }
    var showExtensions by remember { mutableStateOf(false) }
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

    LaunchedEffect(activeTab?.id, activeTab?.url) {
        val u = activeTab?.url.orEmpty()
        addressInput = if (u == BrowserTabState.ABOUT_HOME) "" else u
    }

    val isBookmarked = activeTab != null && store.isBookmarked(activeTab.url)

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Tablet/Landscape top horizontal tab strip + full toolbar (with optional custom Tab Bar image ONLY)
            if (isTablet) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (tabBarBitmap != null) {
                        Image(
                            bitmap = tabBarBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surface.copy(alpha = if (settings.grayscaleMode) 0.80f else 0.62f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = if (settings.grayscaleMode) 0.86f else 0.76f)
                                        )
                                    )
                                )
                        )
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        TabletTabStrip(
                            tabs = tabs,
                            activeTabId = activeTabId,
                            hasCustomBg = tabBarBitmap != null,
                            onSelect = { tabManager.switchToTab(it) },
                            onClose = { tabManager.closeTab(it) },
                            onNewTab = {
                                runCatching { tabManager.createTab(BrowserTabState.ABOUT_HOME, true) }
                                    .onFailure { onToast("$actionErrPrefix: ${it.message}") }
                            }
                        )
                        TabletToolbar(
                            activeTab = activeTab,
                            addressInput = addressInput,
                            isBookmarked = isBookmarked,
                            isDevToolsOpen = isDevToolsOpen,
                            hasCustomBg = tabBarBitmap != null,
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
                                        store.addBookmark(it.title, it.url)
                                        onToast(bookmarkSavedText)
                                    }
                                }.onFailure { onToast("$actionErrPrefix: ${it.message}") }
                            },
                            onToggleDesktop = { tabManager.toggleDesktopMode() },
                            onToggleReader = { tabManager.toggleReaderMode() },
                            onToggleGrayscale = { tabManager.toggleGrayscale() },
                            onZoomOut = { tabManager.adjustZoom(-15) },
                            onZoomIn = { tabManager.adjustZoom(+15) },
                            onToggleFind = { showFindBar = !showFindBar },
                            onOpenExtensions = {
                                tabManager.refreshExtensionsSafe()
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
                            onOpenSettings = { showSettings = true }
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

            // Main content area (+ Resizable Split-Screen DevTools on sw600dp+ tablets)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val activeContent: @Composable (Modifier) -> Unit = { mod ->
                    if (activeTab == null || activeTab.url == BrowserTabState.ABOUT_HOME) {
                        ShriHomeDashboard(
                            modifier = mod,
                            onNavigate = { url -> tabManager.loadInput(url) },
                            onOpenExtensions = {
                                tabManager.extensionManager.refreshList()
                                showExtensions = true
                            },
                            onOpenDevTools = { tabManager.openDevTools(isTablet = isTablet) },
                            onLanguageChange = onLanguageChange,
                            currentLang = settings.languageTag
                        )
                    } else {
                        GeckoViewContainer(
                            session = tabManager.getSession(activeTab.id),
                            modifier = mod
                        )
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
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    OutlinedTextField(
                        value = addressInput,
                        onValueChange = { addressInput = it },
                        placeholder = {
                            Text(
                                stringResource(R.string.search_or_enter_url),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (activeTab?.isSecure == true) Icons.Outlined.Lock else Icons.Outlined.Home,
                                contentDescription = null,
                                tint = if (activeTab?.isSecure == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { tabManager.loadInput(addressInput) }),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f)
                    )

                    // Tab switcher badge
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(8.dp))
                            .clickable { showTabGrid = true }
                    ) {
                        Text("${tabs.size}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Box {
                        IconButton(onClick = { showOverflow = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.more_options))
                        }
                        DropdownMenu(expanded = showOverflow, onDismissRequest = { showOverflow = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.back)) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null) },
                                enabled = activeTab?.canGoBack == true,
                                onClick = { showOverflow = false; tabManager.goBack() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.forward)) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowForward, null) },
                                enabled = activeTab?.canGoForward == true,
                                onClick = { showOverflow = false; tabManager.goForward() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(if (activeTab?.isLoading == true) R.string.stop else R.string.reload)) },
                                leadingIcon = { Icon(Icons.Outlined.Refresh, null) },
                                onClick = {
                                    showOverflow = false
                                    if (activeTab?.isLoading == true) tabManager.stop() else tabManager.reload()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.new_tab)) },
                                leadingIcon = { Icon(Icons.Outlined.Add, null) },
                                onClick = { showOverflow = false; tabManager.createTab(BrowserTabState.ABOUT_HOME, true) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.extensions)) },
                                leadingIcon = { Icon(Icons.Outlined.Extension, null) },
                                onClick = {
                                    showOverflow = false
                                    tabManager.refreshExtensionsSafe()
                                    showExtensions = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.devtools)) },
                                leadingIcon = { Icon(Icons.Outlined.Code, null) },
                                onClick = { showOverflow = false; tabManager.openDevTools(isTablet = false) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(if (activeTab?.isDesktopMode == true) R.string.mobile_mode else R.string.desktop_mode)) },
                                leadingIcon = { Icon(if (activeTab?.isDesktopMode == true) Icons.Outlined.PhoneAndroid else Icons.Outlined.DesktopWindows, null) },
                                onClick = { showOverflow = false; tabManager.toggleDesktopMode() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.find_in_page)) },
                                leadingIcon = { Icon(Icons.Outlined.FindInPage, null) },
                                onClick = { showOverflow = false; showFindBar = true }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.reader_mode)) },
                                leadingIcon = { Icon(Icons.Outlined.MenuBook, null) },
                                onClick = { showOverflow = false; tabManager.toggleReaderMode() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.grayscale_mode)) },
                                leadingIcon = { Icon(Icons.Outlined.Contrast, null) },
                                onClick = { showOverflow = false; tabManager.toggleGrayscale() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.bookmarks)) },
                                leadingIcon = { Icon(Icons.Outlined.Bookmark, null) },
                                onClick = { showOverflow = false; showBookmarks = true }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.downloads)) },
                                leadingIcon = { Icon(Icons.Outlined.Download, null) },
                                onClick = { showOverflow = false; showDownloads = true }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.share_url)) },
                                leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                onClick = {
                                    showOverflow = false
                                    runCatching {
                                        activeTab?.url?.let { url ->
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, url)
                                            }
                                            context.startActivity(Intent.createChooser(share, null))
                                        }
                                    }.onFailure { onToast("$actionErrPrefix: ${it.message}") }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.copy_url)) },
                                leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                                onClick = {
                                    showOverflow = false
                                    runCatching {
                                        activeTab?.url?.let { url ->
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("url", url))
                                            onToast(copiedText)
                                        }
                                    }.onFailure { onToast("$actionErrPrefix: ${it.message}") }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.session_purge)) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { showOverflow = false; showPurgeDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings)) },
                                leadingIcon = { Icon(Icons.Outlined.Settings, null) },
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
            extensions = extensions,
            statusMessage = extStatus,
            onInstallFromUrl = { url -> scope.launch { tabManager.extensionManager.installFromAmoOrUrl(url) } },
            onPickLocalXpi = onPickLocalXpi,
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
            onPickTabBarImage = onPickTabBarImage,
            onResetTabBarImage = onResetTabBarImage,
            onOpenUrl = { url -> tabManager.createTab(url, switchTo = true) },
            onSessionPurge = { showPurgeDialog = true },
            onToast = onToast,
            onDismiss = { showSettings = false }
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
    hasCustomBg: Boolean = false,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
    onNewTab: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        tabs.forEach { tab ->
            val selected = tab.id == activeTabId
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .background(
                        when {
                            selected -> MaterialTheme.colorScheme.surface.copy(alpha = if (hasCustomBg) 0.92f else 1f)
                            hasCustomBg -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            else -> Color.Transparent
                        }
                    )
                    .clickable { onSelect(tab.id) }
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Text(
                    tab.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.width(140.dp)
                )
                IconButton(onClick = { onClose(tab.id) }, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close_tab), modifier = Modifier.size(14.dp))
                }
            }
        }
        IconButton(onClick = onNewTab, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.new_tab))
        }
    }
}

@Composable
private fun TabletToolbar(
    activeTab: BrowserTabState?,
    addressInput: String,
    isBookmarked: Boolean,
    isDevToolsOpen: Boolean,
    hasCustomBg: Boolean = false,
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
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onToggleFind: () -> Unit,
    onOpenExtensions: () -> Unit,
    onToggleDevTools: () -> Unit,
    onSessionPurge: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (hasCustomBg) MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surface
            )
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        IconButton(onClick = onBack, enabled = activeTab?.canGoBack == true) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) }
        IconButton(onClick = onForward, enabled = activeTab?.canGoForward == true) { Icon(Icons.AutoMirrored.Outlined.ArrowForward, stringResource(R.string.forward)) }
        IconButton(onClick = onReloadOrStop) { Icon(Icons.Outlined.Refresh, stringResource(R.string.reload)) }
        IconButton(onClick = onHome) { Icon(Icons.Outlined.Home, stringResource(R.string.home)) }

        OutlinedTextField(
            value = addressInput,
            onValueChange = onAddressChange,
            placeholder = { Text(stringResource(R.string.search_or_enter_url), maxLines = 1) },
            leadingIcon = { Icon(Icons.Outlined.Lock, null, modifier = Modifier.size(16.dp)) },
            trailingIcon = {
                IconButton(onClick = onToggleBookmark) {
                    Icon(if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder, stringResource(R.string.bookmark_page))
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { onSubmitUrl() }),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
        )

        IconButton(onClick = onToggleDesktop) {
            Icon(
                if (activeTab?.isDesktopMode == true) Icons.Outlined.DesktopWindows else Icons.Outlined.PhoneAndroid,
                stringResource(R.string.desktop_mode),
                tint = if (activeTab?.isDesktopMode == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(onClick = onZoomOut) { Icon(Icons.Outlined.ZoomOut, stringResource(R.string.zoom_out)) }
        IconButton(onClick = onZoomIn) { Icon(Icons.Outlined.ZoomIn, stringResource(R.string.zoom_in)) }
        IconButton(onClick = onToggleFind) { Icon(Icons.Outlined.FindInPage, stringResource(R.string.find_in_page)) }
        IconButton(onClick = onToggleReader) { Icon(Icons.Outlined.MenuBook, stringResource(R.string.reader_mode)) }
        IconButton(onClick = onToggleGrayscale) { Icon(Icons.Outlined.Contrast, stringResource(R.string.grayscale_mode)) }
        IconButton(onClick = onOpenExtensions) { Icon(Icons.Outlined.Extension, stringResource(R.string.extensions)) }
        IconButton(onClick = onToggleDevTools) {
            Icon(
                Icons.Outlined.Code,
                stringResource(R.string.devtools),
                tint = if (isDevToolsOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(onClick = onOpenBookmarks) { Icon(Icons.Outlined.Bookmark, stringResource(R.string.bookmarks)) }
        IconButton(onClick = onOpenDownloads) { Icon(Icons.Outlined.Download, stringResource(R.string.downloads)) }
        IconButton(onClick = onSessionPurge) { Icon(Icons.Outlined.DeleteForever, stringResource(R.string.session_purge), tint = MaterialTheme.colorScheme.error) }
        IconButton(onClick = onOpenSettings) { Icon(Icons.Outlined.Settings, stringResource(R.string.settings)) }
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
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.engine_badge),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.new_tab_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(22.dp))
        Text(stringResource(R.string.quick_links), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickLinkCard("Firefox Add-ons", "addons.mozilla.org") {
                onNavigate("https://addons.mozilla.org/en-US/android/")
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
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
            .width(152.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
