/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.R
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserTabState
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ThemeMode

/**
 * Clean-room Material 3 Overflow Menu Sheet for Shriradhakrishna Anveshaka Agni:
 * - Portrait: rounded bottom sheet card
 * - Wide landscape tablet: right-anchored floating card (~420dp max width)
 * Zero third-party browser logos, accounts, or cloud lock-in.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverflowMenuSheet(
    isWideScreen: Boolean,
    activeTab: BrowserTabState?,
    isBookmarked: Boolean,
    profileName: String,
    themeMode: ThemeMode,
    grayscaleMode: Boolean,
    vpnBadgeText: String,
    vpnActive: Boolean,
    showDevTools: Boolean,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onBookmarkPage: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenPasswords: () -> Unit,
    onNewTab: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomReset: () -> Unit,
    onZoomIn: () -> Unit,
    onToggleDesktop: () -> Unit,
    onToggleReader: () -> Unit,
    onToggleDarkLight: () -> Unit,
    onToggleGrayscale: () -> Unit,
    onToggleFind: () -> Unit,
    onOpenVpn: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenLocalBackup: () -> Unit,
    onOpenImportBackup: () -> Unit,
    onOpenCustomizeHome: () -> Unit,
    onOpenDevTools: () -> Unit,
    onCopyUrl: () -> Unit,
    onShareUrl: () -> Unit,
    onOpenSettings: () -> Unit,
    onSessionPurge: () -> Unit,
    onQuitApp: () -> Unit
) {
    var showMore by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = if (isWideScreen) Alignment.TopEnd else Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f))
                .clickable(onClick = onDismiss)
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = if (isWideScreen) 58.dp else 16.dp,
                    bottom = if (isWideScreen) 16.dp else 12.dp
                )
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .heightIn(max = 760.dp)
                    .clickable(enabled = false) {}
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.42f))
                    )

                    // Top 4-action segmented bar: Back | Forward | Share | Stop/Reload
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 6.dp)
                        ) {
                            TopActionCell(
                                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                label = stringResource(R.string.back),
                                enabled = activeTab?.canGoBack == true,
                                modifier = Modifier.weight(1f)
                            ) { onDismiss(); onBack() }
                            TopActionCell(
                                icon = Icons.AutoMirrored.Outlined.ArrowForward,
                                label = stringResource(R.string.forward),
                                enabled = activeTab?.canGoForward == true,
                                modifier = Modifier.weight(1f)
                            ) { onDismiss(); onForward() }
                            TopActionCell(
                                icon = Icons.Outlined.Share,
                                label = stringResource(R.string.share_url),
                                enabled = activeTab != null,
                                modifier = Modifier.weight(1f)
                            ) { onDismiss(); onShareUrl() }
                            TopActionCell(
                                icon = if (activeTab?.isLoading == true) Icons.Outlined.Close else Icons.Outlined.Refresh,
                                label = stringResource(if (activeTab?.isLoading == true) R.string.stop else R.string.reload),
                                enabled = activeTab != null,
                                modifier = Modifier.weight(1f)
                            ) { onDismiss(); onReloadOrStop() }
                        }
                    }

                    // Primary page controls: Bookmark page | Find in page | Desktop site switch
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            MenuSimpleRow(
                                icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                title = stringResource(R.string.bookmark_page),
                                accentTint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                onClick = { onDismiss(); onBookmarkPage() }
                            )
                            RowDivider()
                            MenuSimpleRow(
                                icon = Icons.Outlined.FindInPage,
                                title = stringResource(R.string.find_in_page),
                                onClick = { onDismiss(); onToggleFind() }
                            )
                            RowDivider()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDismiss(); onToggleDesktop() }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Outlined.DesktopWindows, null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    stringResource(R.string.desktop_mode),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = activeTab?.isDesktopMode == true,
                                    onCheckedChange = { onDismiss(); onToggleDesktop() }
                                )
                            }
                        }
                    }

                    // Featured Extensions pill card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onDismiss(); onOpenExtensions() }
                    ) {
                        MenuFeatureRow(
                            icon = Icons.Outlined.Extension,
                            title = stringResource(R.string.extensions_and_themes),
                            subtitle = stringResource(R.string.extensions_themes_subtitle),
                            trailing = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            onClick = { onDismiss(); onOpenExtensions() }
                        )
                    }

                    // 4-column segmented quick bar: History | Bookmarks | Downloads | Passwords
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            QuickMenuTile(Icons.Outlined.History, stringResource(R.string.history), Modifier.weight(1f)) {
                                onDismiss(); onOpenHistory()
                            }
                            QuickMenuTile(Icons.Outlined.Bookmark, stringResource(R.string.bookmarks), Modifier.weight(1f)) {
                                onDismiss(); onOpenBookmarks()
                            }
                            QuickMenuTile(Icons.Outlined.Download, stringResource(R.string.downloads), Modifier.weight(1f)) {
                                onDismiss(); onOpenDownloads()
                            }
                            QuickMenuTile(Icons.Outlined.Key, stringResource(R.string.passwords_label), Modifier.weight(1f)) {
                                onDismiss(); onOpenPasswords()
                            }
                        }
                    }

                    // Local Profile & Backup card (zero cloud account lock-in)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            MenuFeatureRow(
                                icon = Icons.Outlined.AccountCircle,
                                title = profileName.ifBlank { stringResource(R.string.local_profile_backup) },
                                subtitle = stringResource(R.string.local_profile_backup_sub),
                                trailing = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                onClick = { onDismiss(); onOpenLocalBackup() }
                            )
                            RowDivider()
                            MenuSimpleRow(
                                icon = Icons.Outlined.Palette,
                                title = stringResource(R.string.customize_homepage),
                                onClick = { onDismiss(); onOpenCustomizeHome() }
                            )
                            RowDivider()
                            MenuFeatureRow(
                                icon = Icons.Outlined.Shield,
                                title = stringResource(R.string.vpn_title),
                                subtitle = vpnBadgeText,
                                accentTint = if (vpnActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                trailing = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                onClick = { onDismiss(); onOpenVpn() }
                            )
                            // Shriradhakrishna DevTools row ONLY when Developer Settings gate is ON
                            if (showDevTools) {
                                RowDivider()
                                MenuFeatureRow(
                                    icon = Icons.Outlined.Code,
                                    title = stringResource(R.string.srk_devtools_title),
                                    subtitle = stringResource(R.string.devtools_subtitle_short),
                                    trailing = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    onClick = { onDismiss(); onOpenDevTools() }
                                )
                            }
                            RowDivider()
                            MenuSimpleRow(
                                icon = Icons.Outlined.Settings,
                                title = stringResource(R.string.settings),
                                trailing = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                onClick = { onDismiss(); onOpenSettings() }
                            )
                        }
                    }

                    // Expandable More tools (Zoom, Theme, Grayscale, Reader, New Tab, Import, Copy, Purge)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showMore = !showMore }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    stringResource(R.string.more_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    if (showMore) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            AnimatedVisibility(visible = showMore) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                                ) {
                                    // Inline Zoom Pill
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                                        ) {
                                            Text(stringResource(R.string.zoom_controls), style = MaterialTheme.typography.bodyMedium)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = onZoomOut) { Text("−", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                                                Text(
                                                    "${activeTab?.zoomPercent ?: 100}%",
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable(onClick = onZoomReset)
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                                IconButton(onClick = onZoomIn) { Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                                            }
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterChip(
                                            selected = false,
                                            onClick = { onDismiss(); onNewTab() },
                                            leadingIcon = { Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(stringResource(R.string.new_tab)) }
                                        )
                                        FilterChip(
                                            selected = activeTab?.isReaderMode == true,
                                            onClick = { onDismiss(); onToggleReader() },
                                            leadingIcon = { Icon(Icons.Outlined.MenuBook, null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(stringResource(R.string.reader_mode)) }
                                        )
                                        FilterChip(
                                            selected = themeMode == ThemeMode.DARK,
                                            onClick = { onToggleDarkLight() },
                                            leadingIcon = {
                                                Icon(
                                                    if (themeMode == ThemeMode.DARK) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                                    null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(stringResource(if (themeMode == ThemeMode.DARK) R.string.theme_dark else R.string.theme_light)) }
                                        )
                                        FilterChip(
                                            selected = grayscaleMode,
                                            onClick = { onToggleGrayscale() },
                                            leadingIcon = { Icon(Icons.Outlined.Contrast, null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(stringResource(R.string.grayscale_short)) }
                                        )
                                        FilterChip(
                                            selected = false,
                                            onClick = { onDismiss(); onCopyUrl() },
                                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(stringResource(R.string.copy_url)) }
                                        )
                                        FilterChip(
                                            selected = false,
                                            onClick = { onDismiss(); onOpenImportBackup() },
                                            leadingIcon = { Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(stringResource(R.string.import_backup)) }
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onDismiss(); onSessionPurge() }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Outlined.DeleteForever, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                stringResource(R.string.session_purge),
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Quit Shriradhakrishna Anveshaka Agni pill with circular accent X badge
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onDismiss(); onQuitApp() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    Icons.Rounded.Cancel,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                stringResource(R.string.quit_app),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 14.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
    )
}

@Composable
private fun TopActionCell(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.4f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun QuickMenuTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp)
    ) {
        Icon(icon, null, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MenuSimpleRow(
    icon: ImageVector,
    title: String,
    accentTint: Color = MaterialTheme.colorScheme.onSurface,
    trailing: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Icon(icon, null, tint = accentTint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Icon(trailing, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun MenuFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentTint: Color = MaterialTheme.colorScheme.primary,
    trailing: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Icon(icon, null, tint = accentTint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            Icon(trailing, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}
