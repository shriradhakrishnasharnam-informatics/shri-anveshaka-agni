/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components

import android.app.DownloadManager
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DeveloperGate
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.extensions.ExtensionStoreClient
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.extensions.StoreExtensionItem
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.BuildConfig
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.R
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.Bookmark
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserSettings
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserTabState
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ContextMenuKind
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ContextMenuTarget
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DoHMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DownloadItem
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.InstalledExtensionInfo
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.PermissionAuditRequest
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.SearchEngine
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.SitePermissionPrompt
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ThemeMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.TrackingProtectionLevel
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.UpdateReleaseInfo
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.themes.AgniFirefoxTheme
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.updater.UpdateChecker
import kotlinx.coroutines.launch

/**
 * Crash-proof modal dialog sheet compatible with GeckoView SurfaceView and
 * Android 14/15/16 tablets (avoids Material3 ModalBottomSheet SheetState /
 * AppCompat theme / EdgeToEdge crashes).
 */
@Composable
fun SafeModalSheet(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.50f))
                .clickable(onClick = onDismissRequest)
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .imePadding()
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .heightIn(max = 680.dp)
                    .clickable(enabled = false) {}
            ) {
                Box(modifier = Modifier.padding(vertical = 8.dp)) {
                    content()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrashRecoveryDialog(
    crashLog: String,
    onCopyLog: () -> Unit,
    onSaveLog: () -> Unit,
    onSafeModeStart: () -> Unit,
    onDismissAndContinue: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { /* Keep visible until user picks recovery action */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        icon = { Icon(Icons.Outlined.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text(stringResource(R.string.crash_recovery_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.crash_recovery_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 220.dp)
                ) {
                    Text(
                        text = crashLog.take(4000),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(onClick = onCopyLog) {
                        Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.copy_crash_log))
                    }
                    OutlinedButton(onClick = onSaveLog) {
                        Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.save_crash_log))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onSafeModeStart) {
                Text(stringResource(R.string.safe_mode_start))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissAndContinue) {
                Text(stringResource(R.string.dismiss_and_continue))
            }
        }
    )
}

@Composable
fun ContextMenuSheet(
    target: ContextMenuTarget,
    onSaveImage: (String) -> Unit,
    onSaveMedia: (String) -> Unit,
    onOpenInNewTab: (String) -> Unit,
    onOpenInBackgroundTab: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onShareUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val hasImage = target.kind == ContextMenuKind.IMAGE || target.kind == ContextMenuKind.IMAGE_AND_LINK
    val hasLink = target.kind == ContextMenuKind.LINK || target.kind == ContextMenuKind.IMAGE_AND_LINK
    val hasVideo = target.kind == ContextMenuKind.VIDEO
    val hasAudio = target.kind == ContextMenuKind.AUDIO
    val headerIcon = when {
        hasImage -> Icons.Outlined.Image
        hasVideo || hasAudio -> Icons.Outlined.VideoLibrary
        else -> Icons.Outlined.Link
    }
    val previewUrl = target.srcUrl ?: target.linkUrl.orEmpty()
    val headerTitle = target.title?.takeIf { it.isNotBlank() }
        ?: target.altText?.takeIf { it.isNotBlank() }
        ?: when {
            hasImage -> stringResource(R.string.context_menu_image_title)
            hasVideo -> stringResource(R.string.context_menu_video_title)
            hasAudio -> stringResource(R.string.context_menu_audio_title)
            else -> stringResource(R.string.context_menu_link_title)
        }

    SafeModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(headerIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(headerTitle, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (previewUrl.isNotBlank()) {
                        Text(
                            previewUrl.take(140),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            if (hasImage && !target.srcUrl.isNullOrBlank()) {
                val imgUrl = target.srcUrl
                ContextActionRow(Icons.Outlined.Download, stringResource(R.string.save_image)) {
                    onDismiss()
                    onSaveImage(imgUrl)
                }
                ContextActionRow(Icons.Outlined.OpenInNew, stringResource(R.string.open_image_new_tab)) {
                    onDismiss()
                    onOpenInNewTab(imgUrl)
                }
                ContextActionRow(Icons.Outlined.ContentCopy, stringResource(R.string.copy_image_address)) {
                    onDismiss()
                    onCopyUrl(imgUrl)
                }
                ContextActionRow(Icons.Outlined.Share, stringResource(R.string.share_image_url)) {
                    onDismiss()
                    onShareUrl(imgUrl)
                }
            }

            if ((hasVideo || hasAudio) && !target.srcUrl.isNullOrBlank()) {
                val mediaUrl = target.srcUrl
                ContextActionRow(Icons.Outlined.Download, stringResource(R.string.save_media)) {
                    onDismiss()
                    onSaveMedia(mediaUrl)
                }
                ContextActionRow(Icons.Outlined.OpenInNew, stringResource(R.string.open_in_new_tab)) {
                    onDismiss()
                    onOpenInNewTab(mediaUrl)
                }
                ContextActionRow(Icons.Outlined.ContentCopy, stringResource(R.string.copy_media_address)) {
                    onDismiss()
                    onCopyUrl(mediaUrl)
                }
            }

            if (hasLink && !target.linkUrl.isNullOrBlank()) {
                if (hasImage) HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                val linkUrl = target.linkUrl
                ContextActionRow(Icons.Outlined.OpenInNew, stringResource(R.string.open_in_new_tab)) {
                    onDismiss()
                    onOpenInNewTab(linkUrl)
                }
                ContextActionRow(Icons.Outlined.Add, stringResource(R.string.open_in_background_tab)) {
                    onDismiss()
                    onOpenInBackgroundTab(linkUrl)
                }
                ContextActionRow(Icons.Outlined.ContentCopy, stringResource(R.string.copy_link)) {
                    onDismiss()
                    onCopyUrl(linkUrl)
                }
                ContextActionRow(Icons.Outlined.Share, stringResource(R.string.share_link)) {
                    onDismiss()
                    onShareUrl(linkUrl)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ContextActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExtensionsSheet(
    initialTab: Int = 0,
    extensions: List<InstalledExtensionInfo>,
    installedThemes: List<AgniFirefoxTheme>,
    activeTheme: AgniFirefoxTheme,
    settings: BrowserSettings,
    statusMessage: String?,
    installingSlugs: Set<String> = emptySet(),
    onInstallStoreAddon: (StoreExtensionItem) -> Unit = {},
    onInstallFromUrl: (String) -> Unit,
    onPickLocalXpi: () -> Unit,
    onPickLocalThemeXpi: () -> Unit,
    onBrowseExtensionStore: () -> Unit = {},
    onBrowseFirefoxThemes: () -> Unit,
    onApplyTheme: (String) -> Unit,
    onDeleteTheme: (String) -> Unit,
    onResetTheme: () -> Unit,
    onPickTabBarImage: () -> Unit,
    onResetTabBarImage: () -> Unit,
    onDimAlphaChange: (Float) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onOpenPopup: (String) -> Unit,
    onOpenOptions: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var storeItems by remember { mutableStateOf<List<StoreExtensionItem>>(emptyList()) }
    var storeLoading by remember { mutableStateOf(false) }
    val localXpiAllowed = DeveloperGate.canInstallLocalXpi(settings)
    val coroutineScope = rememberCoroutineScope()

    val runStoreSearch: (String) -> Unit = { q ->
        coroutineScope.launch {
            storeLoading = true
            storeItems = if (q.isBlank()) {
                ExtensionStoreClient.fetchRecommended()
            } else {
                ExtensionStoreClient.search(q)
            }
            storeLoading = false
        }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 0 && storeItems.isEmpty()) {
            storeLoading = true
            storeItems = ExtensionStoreClient.fetchRecommended()
            storeLoading = false
        }
    }

    val enabledList = remember(extensions) { extensions.filter { it.enabled && !it.isBuiltIn } }
    val disabledList = remember(extensions) { extensions.filter { !it.enabled && !it.isBuiltIn } }
    val builtInList = remember(extensions) { extensions.filter { it.isBuiltIn } }
    val installedIds = remember(extensions) { extensions.map { it.id.lowercase() }.toSet() }
    val installedNames = remember(extensions) { extensions.map { it.name.lowercase() }.toSet() }
    val catalogFiltered = remember(storeItems, installedIds, installedNames) {
        storeItems.filter { item ->
            (item.guid.isBlank() || item.guid.lowercase() !in installedIds) &&
                item.name.lowercase() !in installedNames
        }
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top App Bar (<- Extensions   Search)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                    Text(
                        text = stringResource(if (selectedTab == 0) R.string.extensions else R.string.themes_and_tab_bar),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f).padding(start = 4.dp)
                    )
                    if (selectedTab == 0) {
                        IconButton(onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded && searchQuery.isNotBlank()) {
                                searchQuery = ""
                                runStoreSearch("")
                            }
                        }) {
                            Icon(
                                if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.ext_search_hint)
                            )
                        }
                    }
                }

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.extensions), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.themes_tab_label), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }

                if (selectedTab == 0) {
                    if (searchExpanded) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(stringResource(R.string.ext_search_hint)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { runStoreSearch(searchQuery) }),
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = { runStoreSearch(searchQuery) }) {
                                Text(stringResource(R.string.search_action))
                            }
                        }
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        // ENABLED
                        if (enabledList.isNotEmpty()) {
                            item {
                                ExtSectionHeader(stringResource(R.string.ext_section_enabled))
                            }
                            items(enabledList, key = { "en_${it.id}" }) { ext ->
                                InstalledExtensionRow(
                                    ext = ext,
                                    onToggleEnabled = onToggleEnabled,
                                    onOpenPopup = onOpenPopup,
                                    onOpenOptions = onOpenOptions,
                                    onUninstall = onUninstall
                                )
                            }
                            item { HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) }
                        }

                        // DISABLED
                        if (disabledList.isNotEmpty()) {
                            item {
                                ExtSectionHeader(stringResource(R.string.ext_section_disabled))
                            }
                            items(disabledList, key = { "dis_${it.id}" }) { ext ->
                                InstalledExtensionRow(
                                    ext = ext,
                                    onToggleEnabled = onToggleEnabled,
                                    onOpenPopup = onOpenPopup,
                                    onOpenOptions = onOpenOptions,
                                    onUninstall = onUninstall
                                )
                            }
                            item { HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) }
                        }

                        // RECOMMENDED / STORE SEARCH RESULTS
                        item {
                            ExtSectionHeader(
                                if (searchQuery.isNotBlank()) stringResource(R.string.ext_section_search_results)
                                else stringResource(R.string.ext_section_recommended)
                            )
                        }

                        if (storeLoading && catalogFiltered.isEmpty()) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(stringResource(R.string.ext_store_loading))
                                }
                            }
                        } else if (catalogFiltered.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.ext_store_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                )
                            }
                        } else {
                            items(catalogFiltered, key = { "store_${it.slug}" }) { item ->
                                StoreExtensionRow(
                                    item = item,
                                    isInstalling = installingSlugs.contains(item.slug),
                                    onInstall = { onInstallStoreAddon(item) }
                                )
                            }
                        }

                        item {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onBrowseExtensionStore()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Outlined.OpenInBrowser, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.ext_browse_store_more))
                            }
                        }

                        // BUILT-IN ENGINE BRIDGE (compact read-only row if Developer Mode ON)
                        if (settings.developerModeEnabled && builtInList.isNotEmpty()) {
                            item { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }
                            items(builtInList, key = { "bi_${it.id}" }) { ext ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Outlined.BugReport, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.built_in_agent), fontWeight = FontWeight.Medium)
                                        Text(
                                            "${ext.id} · v${ext.version}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    AssistChip(onClick = {}, label = { Text(stringResource(R.string.ext_badge_builtin)) })
                                }
                            }
                        }

                        // DEVELOPER-ONLY LOCAL .XPI SIDELOAD SECTION (OFF BY DEFAULT!)
                        item {
                            HorizontalDivider(modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
                            if (localXpiAllowed) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.ext_developer_sideload_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedTextField(
                                        value = urlInput,
                                        onValueChange = { urlInput = it },
                                        label = { Text(stringResource(R.string.install_from_amo)) },
                                        placeholder = { Text(stringResource(R.string.extension_url_hint)) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = {
                                                if (urlInput.isNotBlank()) {
                                                    onInstallFromUrl(urlInput.trim())
                                                    urlInput = ""
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(stringResource(R.string.install))
                                        }
                                        OutlinedButton(
                                            onClick = onPickLocalXpi,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.install_local_xpi), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.local_xpi_locked_hint),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Themes & Tab Bar Tab
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        Text(
                            stringResource(R.string.extension_themes_compat_note),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = {
                                onDismiss()
                                onBrowseFirefoxThemes()
                            }) {
                                Icon(Icons.Outlined.OpenInBrowser, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.browse_extension_themes))
                            }
                            if (localXpiAllowed) {
                                OutlinedButton(onClick = onPickLocalThemeXpi) {
                                    Icon(Icons.Outlined.FileOpen, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.install_theme_xpi))
                                }
                            }
                        }

                        HorizontalDivider()
                        Text(stringResource(R.string.tab_bar_bg_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.tab_bar_bg_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(onClick = onPickTabBarImage) {
                                Icon(Icons.Outlined.Image, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.tab_bar_bg_choose))
                            }
                            TextButton(
                                enabled = !settings.tabBarBgImagePath.isNullOrBlank(),
                                onClick = onResetTabBarImage
                            ) {
                                Icon(Icons.Outlined.Restore, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.tab_bar_bg_reset))
                            }
                        }

                        if (!settings.tabBarBgImagePath.isNullOrBlank() || activeTheme.themeFrameImagePath != null) {
                            Column {
                                Text(
                                    "${stringResource(R.string.tab_bar_overlay_dim)}: ${(settings.tabBarBgDimAlpha * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Slider(
                                    value = settings.tabBarBgDimAlpha,
                                    onValueChange = onDimAlphaChange,
                                    valueRange = 0f..0.85f
                                )
                            }
                        }

                        HorizontalDivider()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.installed_themes), style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = onResetTheme) {
                                Icon(Icons.Outlined.Restore, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.reset_default_theme))
                            }
                        }

                        if (installedThemes.isEmpty()) {
                            Text(
                                stringResource(R.string.no_themes_installed),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            installedThemes.forEach { theme ->
                                val isActive = activeTheme.id == theme.id
                                Card(
                                    border = if (isActive) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOfNotNull(
                                                theme.effectiveFrameColor,
                                                theme.toolbar,
                                                theme.tabSelected ?: theme.tabLine
                                            ).take(3).forEach { c ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(c))
                                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(theme.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (theme.version.isNotBlank()) {
                                                Text("v${theme.version}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        TextButton(onClick = { onApplyTheme(theme.id) }) {
                                            Text(stringResource(if (isActive) R.string.theme_active_badge else R.string.apply_theme))
                                        }
                                        IconButton(onClick = { onDeleteTheme(theme.id) }) {
                                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.delete))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
private fun InstalledExtensionRow(
    ext: InstalledExtensionInfo,
    onToggleEnabled: (String, Boolean) -> Unit,
    onOpenPopup: (String) -> Unit,
    onOpenOptions: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (ext.enabled) onOpenPopup(ext.id) }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    Icons.Outlined.Extension,
                    contentDescription = null,
                    tint = if (ext.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ext.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (ext.description.isNotBlank()) {
                    Text(
                        text = ext.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "v${ext.version}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = ext.enabled,
                onCheckedChange = { onToggleEnabled(ext.id, it) }
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(start = 54.dp, top = 2.dp)
        ) {
            if (ext.enabled) {
                TextButton(onClick = { onOpenPopup(ext.id) }) {
                    Text(stringResource(R.string.open_popup))
                }
            }
            if (!ext.optionsPageUrl.isNullOrBlank()) {
                TextButton(onClick = { onOpenOptions(ext.id) }) {
                    Text(stringResource(R.string.open_options))
                }
            }
            TextButton(
                onClick = { onUninstall(ext.id) },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.remove))
            }
        }
    }
}

@Composable
private fun StoreExtensionRow(
    item: StoreExtensionItem,
    isInstalling: Boolean,
    onInstall: () -> Unit
) {
    var iconBmp by remember(item.iconUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(item.iconUrl) {
        if (item.iconUrl.isNotBlank()) {
            iconBmp = ExtensionStoreClient.loadIconBitmap(item.iconUrl)?.asImageBitmap()
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isInstalling, onClick = onInstall)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            val bmp = iconBmp
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().padding(4.dp).clip(RoundedCornerShape(6.dp))
                )
            } else {
                Icon(
                    Icons.Outlined.Extension,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.summary.isNotBlank()) {
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.rating > 0.0 || item.reviewCount > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    val filled = Math.round(item.rating).toInt().coerceIn(0, 5)
                    for (s in 1..5) {
                        Icon(
                            imageVector = if (s <= filled) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = if (s <= filled) Color(0xFFB388FF) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ext_reviews_format, item.reviewCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        if (isInstalling) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.2.dp)
            }
        } else {
            IconButton(onClick = onInstall) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.install),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun ExtensionPermissionAuditDialog(request: PermissionAuditRequest) {
    AlertDialog(
        onDismissRequest = request.onDeny,
        icon = { Icon(Icons.Outlined.Security, contentDescription = null) },
        title = { Text(stringResource(R.string.permissions_audit_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("${request.name} (${request.id})", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.permissions_audit_subtitle), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                if (request.permissions.isNotEmpty()) {
                    Text("Permissions:", fontWeight = FontWeight.Medium)
                    request.permissions.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
                if (request.origins.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Host Access:", fontWeight = FontWeight.Medium)
                    request.origins.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        },
        confirmButton = {
            Button(onClick = request.onApprove) { Text(stringResource(R.string.install)) }
        },
        dismissButton = {
            TextButton(onClick = request.onDeny) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun BookmarksSheet(
    bookmarks: List<Bookmark>,
    currentTitle: String,
    currentUrl: String,
    onAddCurrent: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onRemove: (String) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = bookmarks.filter {
        query.isBlank() || it.title.contains(query, true) || it.url.contains(query, true)
    }

    SafeModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .heightIn(max = 560.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.bookmarks), style = MaterialTheme.typography.titleMedium)
                Row {
                    if (currentUrl.isNotBlank() && currentUrl != BrowserTabState.ABOUT_HOME) {
                        IconButton(onClick = { onAddCurrent(currentTitle, currentUrl) }) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = stringResource(R.string.bookmark_page))
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.export_bookmarks))
                }
                OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.import_bookmarks))
                }
            }
            Spacer(Modifier.height(10.dp))
            if (filtered.isEmpty()) {
                Text(stringResource(R.string.no_bookmarks), modifier = Modifier.padding(vertical = 20.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { b ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onOpenUrl(b.url)
                                    onDismiss()
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(b.url, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onRemove(b.id) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.delete))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun DownloadsSheet(
    downloads: List<DownloadItem>,
    onRemove: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    SafeModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .heightIn(max = 480.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.downloads), style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                }
            }
            Spacer(Modifier.height(8.dp))
            if (downloads.isEmpty()) {
                Text(stringResource(R.string.no_downloads), modifier = Modifier.padding(vertical = 24.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(downloads, key = { it.id }) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.fileName, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${item.mimeType} • ${item.status}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = {
                                    runCatching {
                                        val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
                                        context.startActivity(intent)
                                    }
                                }) {
                                    Text(stringResource(R.string.open_file))
                                }
                                IconButton(onClick = { onRemove(item.id) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.delete))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun TabGridSheet(
    tabs: List<BrowserTabState>,
    activeTabId: String?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onPurgeAll: () -> Unit,
    onDismiss: () -> Unit
) {
    SafeModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .heightIn(max = 540.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("${stringResource(R.string.tabs)} (${tabs.size})", style = MaterialTheme.typography.titleMedium)
                Row {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onPurgeAll()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.session_purge))
                    }
                    Button(onClick = {
                        onNewTab()
                        onDismiss()
                    }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.new_tab))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isActive = tab.id == activeTabId
                    Card(
                        border = if (isActive) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectTab(tab.id)
                                onDismiss()
                            }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    tab.title,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onCloseTab(tab.id) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close_tab))
                                }
                            }
                            Text(
                                tab.url,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: BrowserSettings,
    bridgePort: Int,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onLanguageChange: (String) -> Unit,
    onOpenThemesSheet: () -> Unit,
    onPickTabBarImage: () -> Unit,
    onResetTabBarImage: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSessionPurge: () -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var latestRelease by remember { mutableStateOf<UpdateReleaseInfo?>(null) }

    val upToDateMsg = stringResource(R.string.up_to_date)
    val updateAvailMsg = stringResource(R.string.update_available)
    val updateErrMsg = stringResource(R.string.update_error)
    val shaOkMsg = stringResource(R.string.sha_verified)
    val shaFailMsg = stringResource(R.string.sha_mismatch)

    SafeModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                }
            }

            SectionTitle(stringResource(R.string.appearance_section))
            Text(stringResource(R.string.language), style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.languageTag == "en",
                    onClick = { onLanguageChange("en") },
                    label = { Text("English") }
                )
                FilterChip(
                    selected = settings.languageTag == "hi",
                    onClick = { onLanguageChange("hi") },
                    label = { Text("हिन्दी") }
                )
                FilterChip(
                    selected = settings.languageTag == "sa",
                    onClick = { onLanguageChange("sa") },
                    label = { Text("संस्कृतम्") }
                )
            }

            Text(stringResource(R.string.theme_mode), style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = settings.themeMode == ThemeMode.SYSTEM, onClick = { onUpdateSettings { it.copy(themeMode = ThemeMode.SYSTEM) } }, label = { Text(stringResource(R.string.theme_system)) })
                FilterChip(selected = settings.themeMode == ThemeMode.LIGHT, onClick = { onUpdateSettings { it.copy(themeMode = ThemeMode.LIGHT) } }, label = { Text(stringResource(R.string.theme_light)) })
                FilterChip(selected = settings.themeMode == ThemeMode.DARK, onClick = { onUpdateSettings { it.copy(themeMode = ThemeMode.DARK) } }, label = { Text(stringResource(R.string.theme_dark)) })
            }
            SettingSwitchRow(
                label = stringResource(R.string.grayscale_mode),
                checked = settings.grayscaleMode,
                onCheckedChange = { v -> onUpdateSettings { it.copy(grayscaleMode = v) } }
            )

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenThemesSheet()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Palette, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.themes_and_tab_bar))
            }

            Text(stringResource(R.string.tab_bar_bg_title), style = MaterialTheme.typography.labelMedium)
            Text(
                stringResource(R.string.tab_bar_bg_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onPickTabBarImage) {
                    Icon(Icons.Outlined.Image, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.tab_bar_bg_choose))
                }
                TextButton(
                    enabled = !settings.tabBarBgImagePath.isNullOrBlank(),
                    onClick = onResetTabBarImage
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.tab_bar_bg_reset))
                }
            }

            HorizontalDivider()
            SectionTitle(stringResource(R.string.search_section))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchEngine.entries.forEach { engine ->
                    FilterChip(
                        selected = settings.searchEngine == engine,
                        onClick = { onUpdateSettings { it.copy(searchEngine = engine) } },
                        label = { Text(engine.label) }
                    )
                }
            }
            if (settings.searchEngine == SearchEngine.CUSTOM) {
                OutlinedTextField(
                    value = settings.customSearchUrl,
                    onValueChange = { url -> onUpdateSettings { it.copy(customSearchUrl = url) } },
                    label = { Text(stringResource(R.string.custom_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SettingSwitchRow(
                label = stringResource(R.string.global_desktop_default),
                checked = settings.globalDesktopMode,
                onCheckedChange = { v -> onUpdateSettings { it.copy(globalDesktopMode = v) } }
            )

            HorizontalDivider()
            SectionTitle(stringResource(R.string.privacy_section))
            Text(stringResource(R.string.tracking_protection), style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = settings.trackingProtection == TrackingProtectionLevel.STRICT, onClick = { onUpdateSettings { it.copy(trackingProtection = TrackingProtectionLevel.STRICT) } }, label = { Text(stringResource(R.string.etp_strict)) })
                FilterChip(selected = settings.trackingProtection == TrackingProtectionLevel.STANDARD, onClick = { onUpdateSettings { it.copy(trackingProtection = TrackingProtectionLevel.STANDARD) } }, label = { Text(stringResource(R.string.etp_standard)) })
                FilterChip(selected = settings.trackingProtection == TrackingProtectionLevel.OFF, onClick = { onUpdateSettings { it.copy(trackingProtection = TrackingProtectionLevel.OFF) } }, label = { Text(stringResource(R.string.etp_off)) })
            }
            SettingSwitchRow(
                label = stringResource(R.string.https_only),
                checked = settings.httpsOnly,
                onCheckedChange = { v -> onUpdateSettings { it.copy(httpsOnly = v) } }
            )
            SettingSwitchRow(
                label = stringResource(R.string.webrtc_hardening),
                checked = settings.webRtcHardening,
                onCheckedChange = { v -> onUpdateSettings { it.copy(webRtcHardening = v) } }
            )
            Text(stringResource(R.string.doh_mode), style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = settings.dohMode == DoHMode.OFF, onClick = { onUpdateSettings { it.copy(dohMode = DoHMode.OFF) } }, label = { Text(stringResource(R.string.doh_off)) })
                FilterChip(selected = settings.dohMode == DoHMode.INCREASED, onClick = { onUpdateSettings { it.copy(dohMode = DoHMode.INCREASED) } }, label = { Text(stringResource(R.string.doh_increased)) })
                FilterChip(selected = settings.dohMode == DoHMode.MAX, onClick = { onUpdateSettings { it.copy(dohMode = DoHMode.MAX) } }, label = { Text(stringResource(R.string.doh_max)) })
            }
            if (settings.dohMode != DoHMode.OFF) {
                OutlinedTextField(
                    value = settings.dohUri,
                    onValueChange = { uri -> onUpdateSettings { it.copy(dohUri = uri) } },
                    label = { Text(stringResource(R.string.doh_uri_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider()
            SectionTitle(stringResource(R.string.devtools))
            Text(
                "${stringResource(R.string.devtools_bridge_status)}: 127.0.0.1:$bridgePort",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SettingSwitchRow(
                label = stringResource(R.string.devtools_remote_debug),
                checked = settings.remoteDebuggingEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(remoteDebuggingEnabled = v) } }
            )
            Text(
                stringResource(R.string.devtools_remote_debug_desc),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSessionPurge()
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.session_purge))
            }

            HorizontalDivider()
            SectionTitle(stringResource(R.string.updates_section))
            Text("${stringResource(R.string.version_label)}: ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
            Text("${stringResource(R.string.geckoview_label)}: ${BuildConfig.GECKOVIEW_VERSION}", style = MaterialTheme.typography.bodyMedium)
            Text("${stringResource(R.string.package_id_label)}: ${BuildConfig.APPLICATION_ID}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Button(
                enabled = !checkingUpdate,
                onClick = {
                    checkingUpdate = true
                    updateStatus = null
                    scope.launch {
                        val res = UpdateChecker.checkLatestRelease()
                        checkingUpdate = false
                        res.onSuccess { info ->
                            latestRelease = info
                            updateStatus = if (UpdateChecker.isNewerVersion(info.version)) {
                                "$updateAvailMsg: ${info.tagName}"
                            } else {
                                "$upToDateMsg (${info.tagName})"
                            }
                        }.onFailure {
                            updateStatus = updateErrMsg
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                if (checkingUpdate) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(end = 8.dp))
                } else {
                    Icon(Icons.Outlined.SystemUpdate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                }
                Text(stringResource(R.string.check_updates))
            }
            val currentUpdateMsg = updateStatus
            if (!currentUpdateMsg.isNullOrBlank()) {
                Text(currentUpdateMsg, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            val rel = latestRelease
            if (rel != null && rel.apkDownloadUrl != null && UpdateChecker.isNewerVersion(rel.version)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val dl = UpdateChecker.downloadAndVerifyApk(context, rel)
                            dl.onSuccess { file ->
                                onToast(shaOkMsg)
                                UpdateChecker.launchApkInstaller(context, file)
                            }.onFailure {
                                onToast(shaFailMsg)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.download_and_verify))
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.brand_initiative), fontWeight = FontWeight.SemiBold)
            TextButton(onClick = {
                onOpenUrl(BuildConfig.SOURCE_URL)
                onDismiss()
            }) {
                Icon(Icons.Outlined.OpenInBrowser, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.source_code_label))
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SitePermissionDialog(
    prompt: SitePermissionPrompt,
    onDismiss: () -> Unit
) {
    val labelRes = when (prompt.permissionType) {
        "camera" -> R.string.permission_camera
        "microphone" -> R.string.permission_microphone
        "location" -> R.string.permission_location
        "notifications" -> R.string.permission_notifications
        "clipboard" -> R.string.permission_clipboard
        "autoplay" -> R.string.permission_autoplay
        else -> R.string.permission_generic
    }
    AlertDialog(
        onDismissRequest = {
            prompt.onDeny()
            onDismiss()
        },
        icon = { Icon(Icons.Outlined.Security, contentDescription = null) },
        title = { Text(stringResource(R.string.permission_request_title)) },
        text = {
            Column {
                Text(prompt.uri, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(labelRes))
            }
        },
        confirmButton = {
            Button(onClick = {
                prompt.onAllow()
                onDismiss()
            }) { Text(stringResource(R.string.allow)) }
        },
        dismissButton = {
            TextButton(onClick = {
                prompt.onDeny()
                onDismiss()
            }) { Text(stringResource(R.string.deny)) }
        }
    )
}

@Composable
fun SessionPurgeDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text(stringResource(R.string.session_purge_confirm)) },
        text = { Text(stringResource(R.string.session_purge_desc)) },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                onClick = {
                    onDismiss()
                    onConfirm()
                }
            ) { Text(stringResource(R.string.session_purge)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun HistorySheet(
    history: List<`in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.HistoryEntry>,
    onOpenUrl: (String) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    SafeModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .heightIn(max = 520.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.history), style = MaterialTheme.typography.titleMedium)
                Row {
                    if (history.isNotEmpty()) {
                        TextButton(onClick = onClearHistory) {
                            Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (history.isEmpty()) {
                Text(stringResource(R.string.no_history), modifier = Modifier.padding(vertical = 20.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(history) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onOpenUrl(item.url)
                                    onDismiss()
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(item.title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.url, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
