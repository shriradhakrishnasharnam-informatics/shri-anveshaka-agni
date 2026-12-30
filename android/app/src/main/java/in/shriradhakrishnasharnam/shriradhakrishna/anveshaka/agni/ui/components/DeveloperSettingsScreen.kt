/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.R
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserSettings

/**
 * Dedicated Settings -> Advanced -> Developer Settings screen.
 * ALL switches default strictly to FALSE on fresh install.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperSettingsScreen(
    settings: BrowserSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onOpenInternalUrl: (String) -> Unit,
    onOpenDevTools: () -> Unit
) {
    BackHandler(onBack = onBack)
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
                }
                Text(stringResource(R.string.developer_settings_title), style = MaterialTheme.typography.headlineSmall)
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.widthIn(max = 780.dp).fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                            DevSwitchRow(
                                title = stringResource(R.string.dev_master_switch),
                                desc = stringResource(R.string.dev_master_desc),
                                checked = settings.developerModeEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings {
                                        if (enabled) it.copy(developerModeEnabled = true)
                                        else it.copy(
                                            developerModeEnabled = false,
                                            allowInternalUrls = false,
                                            allowLocalXpiInstall = false,
                                            devtoolsMenuEnabled = false,
                                            remoteDebuggingEnabled = false
                                        )
                                    }
                                }
                            )
                            HorizontalDivider()
                            DevSwitchRow(
                                title = stringResource(R.string.dev_allow_internal_urls),
                                desc = stringResource(R.string.dev_allow_internal_urls_desc),
                                checked = settings.allowInternalUrls,
                                enabled = settings.developerModeEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(allowInternalUrls = v) } }
                            )
                            HorizontalDivider()
                            DevSwitchRow(
                                title = stringResource(R.string.dev_allow_local_xpi),
                                desc = stringResource(R.string.dev_allow_local_xpi_desc),
                                checked = settings.allowLocalXpiInstall,
                                enabled = settings.developerModeEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(allowLocalXpiInstall = v) } }
                            )
                            HorizontalDivider()
                            DevSwitchRow(
                                title = stringResource(R.string.dev_show_devtools),
                                desc = stringResource(R.string.dev_show_devtools_desc),
                                checked = settings.devtoolsMenuEnabled,
                                enabled = settings.developerModeEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(devtoolsMenuEnabled = v) } }
                            )
                            HorizontalDivider()
                            DevSwitchRow(
                                title = stringResource(R.string.devtools_remote_debug),
                                desc = stringResource(R.string.devtools_remote_debug_desc),
                                checked = settings.remoteDebuggingEnabled,
                                enabled = settings.developerModeEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(remoteDebuggingEnabled = v) } }
                            )
                        }
                    }

                    if (settings.developerModeEnabled && settings.allowInternalUrls) {
                        Text(
                            stringResource(R.string.dev_internal_shortcuts),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                OutlinedButton(onClick = { onOpenInternalUrl("agni://version") }) { Text("agni://version") }
                                OutlinedButton(onClick = { onOpenInternalUrl("agni://flags") }) { Text("agni://flags") }
                                OutlinedButton(onClick = { onOpenInternalUrl("agni://config") }) { Text("agni://config") }
                                OutlinedButton(onClick = { onOpenInternalUrl("about:support") }) { Text("about:support") }
                                OutlinedButton(onClick = { onOpenInternalUrl("about:networking") }) { Text("about:networking") }
                                OutlinedButton(onClick = { onOpenInternalUrl("about:memory") }) { Text("about:memory") }
                            }
                        }
                    }

                    if (settings.developerModeEnabled && settings.devtoolsMenuEnabled) {
                        Button(onClick = onOpenDevTools, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.devtools_open))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun DevSwitchRow(
    title: String,
    desc: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.5f))
            Text(desc, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.5f))
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
