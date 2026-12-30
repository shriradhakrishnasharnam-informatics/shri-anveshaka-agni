/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
 * Modern Material 3 Expressive Overflow Menu inspired by Firefox Android:
 * - Portrait: rounded bottom sheet card
 * - Wide landscape tablet: sleek right-anchored floating card (~400dp max width)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverflowMenuSheet(
    isWideScreen: Boolean,
    activeTab: BrowserTabState?,
    themeMode: ThemeMode,
    grayscaleMode: Boolean,
    vpnBadgeText: String,
    vpnActive: Boolean,
    showDevTools: Boolean,
    onDismiss: () -> Unit,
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
    onOpenCustomizeHome: () -> Unit,
    onOpenDevTools: () -> Unit,
    onCopyUrl: () -> Unit,
    onShareUrl: () -> Unit,
    onOpenSettings: () -> Unit,
    onSessionPurge: () -> Unit,
    onQuitApp: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = if (isWideScreen) Alignment.TopEnd else Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(onClick = onDismiss)
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = if (isWideScreen) 58.dp else 16.dp,
                    bottom = if (isWideScreen) 16.dp else 12.dp
                )
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 8.dp,
                shadowElevation = 14.dp,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .clickable(enabled = false) {}
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    )

                    // Top featured Extensions pill
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onDismiss(); onOpenExtensions() }
                    ) {
                        MenuFeatureRow(
                            icon = Icons.Outlined.Extension,
                            title = stringResource(R.string.extensions_and_themes),
                            subtitle = stringResource(R.string.extensions_themes_subtitle),
                            onClick = { onDismiss(); onOpenExtensions() }
                        )
                    }

                    // 4-column quick tiles: History | Bookmarks | Downloads | Passwords
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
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
                        QuickMenuTile(Icons.Outlined.Shield, stringResource(R.string.passwords_label), Modifier.weight(1f)) {
                            onDismiss(); onOpenPasswords()
                        }
                    }

                    // Inline Zoom Pill
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                stringResource(R.string.zoom_controls),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onZoomOut) { Text("−", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                                Text(
                                    "${activeTab?.zoomPercent ?: 100}%",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onZoomReset)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                                IconButton(onClick = onZoomIn) { Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }

                    // Quick Toggle Chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = activeTab?.isDesktopMode == true,
                            onClick = { onDismiss(); onToggleDesktop() },
                            leadingIcon = {
                                Icon(
                                    if (activeTab?.isDesktopMode == true) Icons.Outlined.DesktopWindows else Icons.Outlined.PhoneAndroid,
                                    null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(stringResource(R.string.desktop_mode)) }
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
                            onClick = { onDismiss(); onToggleFind() },
                            leadingIcon = { Icon(Icons.Outlined.FindInPage, null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(R.string.find_in_page)) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onDismiss(); onNewTab() },
                            leadingIcon = { Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(R.string.new_tab)) }
                        )
                    }

                    // Featured grouped rows card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            MenuFeatureRow(
                                icon = Icons.Outlined.Shield,
                                title = stringResource(R.string.vpn_title),
                                subtitle = vpnBadgeText,
                                accentTint = if (vpnActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = { onDismiss(); onOpenVpn() }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            MenuFeatureRow(
                                icon = Icons.Outlined.Bookmark,
                                title = stringResource(R.string.local_profile_backup),
                                subtitle = stringResource(R.string.local_profile_backup_sub),
                                onClick = { onDismiss(); onOpenLocalBackup() }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            MenuFeatureRow(
                                icon = Icons.Outlined.LightMode,
                                title = stringResource(R.string.customize_homepage),
                                subtitle = stringResource(R.string.home_photo_title),
                                onClick = { onDismiss(); onOpenCustomizeHome() }
                            )
                            // Shriradhakrishna DevTools row ONLY shown when Developer Settings toggle is ON!
                            if (showDevTools) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                MenuFeatureRow(
                                    icon = Icons.Outlined.Code,
                                    title = stringResource(R.string.srk_devtools_title),
                                    subtitle = stringResource(R.string.devtools_subtitle_short),
                                    onClick = { onDismiss(); onOpenDevTools() }
                                )
                            }
                        }
                    }

                    // Compact Copy / Share / Settings row
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickMenuTile(Icons.Outlined.ContentCopy, stringResource(R.string.copy_url), Modifier.weight(1f)) {
                            onDismiss(); onCopyUrl()
                        }
                        QuickMenuTile(Icons.Outlined.Share, stringResource(R.string.share_url), Modifier.weight(1f)) {
                            onDismiss(); onShareUrl()
                        }
                        QuickMenuTile(Icons.Outlined.Settings, stringResource(R.string.settings), Modifier.weight(1f)) {
                            onDismiss(); onOpenSettings()
                        }
                    }

                    // Separated Session Purge & Quit Shriradhakrishna Anveshaka Agni row
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onDismiss(); onSessionPurge() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
                            ) {
                                Icon(Icons.Outlined.DeleteForever, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.session_purge), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onDismiss(); onQuitApp() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
                            ) {
                                Text(
                                    stringResource(R.string.quit_app),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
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
}

@Composable
private fun QuickMenuTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            Icon(icon, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MenuFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentTint: Color = MaterialTheme.colorScheme.primary,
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
    }
}
