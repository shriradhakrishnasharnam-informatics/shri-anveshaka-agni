/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.shriradhakrishnasharnam.anveshaka.agni.BuildConfig
import `in`.shriradhakrishnasharnam.anveshaka.agni.R
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.Bookmark
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.BrowserSettings
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.BrowserTabState
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.DoHMode
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.DownloadItem
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.InstalledExtensionInfo
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.PermissionAuditRequest
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.SearchEngine
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.SitePermissionPrompt
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.ThemeMode
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.TrackingProtectionLevel
import `in`.shriradhakrishnasharnam.anveshaka.agni.data.UpdateReleaseInfo
import `in`.shriradhakrishnasharnam.anveshaka.agni.updater.UpdateChecker
import kotlinx.coroutines.launch

/**
 * Crash-proof modal dialog sheet compatible with GeckoView SurfaceView and
 * Android 14/15/16 tablets (avoids Material3 ModalBottomSheet SheetState /
 * AppCompat theme / EdgeToEdge crashes).
 */
@Composable
private fun SafeModalSheet(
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
                    .heightIn(max = 660.dp)
                    .clickable(enabled = false) {}
            ) {
                Box(modifier = Modifier.padding(vertical = 8.dp)) {
                    content()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExtensionsSheet(
    extensions: List<InstalledExtensionInfo>,
    statusMessage: String?,
    onInstallFromUrl: (String) -> Unit,
    onPickLocalXpi: () -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onOpenPopup: (String) -> Unit,
    onOpenOptions: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var urlInput by remember { mutableStateOf("") }

    SafeModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .heightIn(max = 580.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.extensions), style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                }
            }

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text(stringResource(R.string.install_from_amo)) },
                placeholder = { Text(stringResource(R.string.extension_url_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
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
                    Icon(Icons.Outlined.FileOpen, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.install_local_xpi), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    statusMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))

            if (extensions.isEmpty()) {
                Text(
                    stringResource(R.string.no_extensions_installed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(extensions, key = { it.id }) { ext ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (ext.isBuiltIn) stringResource(R.string.built_in_agent) else ext.name,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${ext.id} • v${ext.version}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!ext.isBuiltIn) {
                                        Switch(
                                            checked = ext.enabled,
                                            onCheckedChange = { onToggleEnabled(ext.id, it) }
                                        )
                                    }
                                }
                                if (ext.description.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(ext.description, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                if (ext.permissions.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        ext.permissions.take(6).forEach { perm ->
                                            AssistChip(onClick = {}, label = { Text(perm, style = MaterialTheme.typography.labelMedium) })
                                        }
                                    }
                                }
                                if (!ext.isBuiltIn) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { onOpenPopup(ext.id) }) {
                                            Text(stringResource(R.string.open_popup))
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
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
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

@OptIn(ExperimentalMaterial3Api::class)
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

@OptIn(ExperimentalMaterial3Api::class)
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
                                    Text(item.mimeType, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@OptIn(ExperimentalMaterial3Api::class)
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: BrowserSettings,
    bridgePort: Int,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onLanguageChange: (String) -> Unit,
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

            // Appearance & Language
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

            Spacer(Modifier.height(4.dp))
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
            if (!updateStatus.isNullOrBlank()) {
                Text(updateStatus!!, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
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
