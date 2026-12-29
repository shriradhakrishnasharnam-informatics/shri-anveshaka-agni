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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.BuildConfig
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.R
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserSettings
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DoHMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.HomepagePhotoScale
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.HomepagePhotoStyle
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.SearchEngine
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ThemeMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.TrackingProtectionLevel
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.UpdateReleaseInfo
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.updater.UpdateChecker
import kotlinx.coroutines.launch

/**
 * Full-screen modern Material 3 Expressive Settings destination with
 * live instant search filtering across all 5 grouped preference sections.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    vpnBadgeText: String,
    onBack: () -> Unit,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onLanguageChange: (String) -> Unit,
    onOpenThemesSheet: () -> Unit,
    onOpenExtensionsSheet: () -> Unit,
    onOpenVpnSheet: () -> Unit,
    onOpenDevTools: () -> Unit,
    onPickTabBarImage: () -> Unit,
    onResetTabBarImage: () -> Unit,
    onPickHomePhoto: () -> Unit,
    onResetHomePhoto: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSessionPurge: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var latestRelease by remember { mutableStateOf<UpdateReleaseInfo?>(null) }

    val upToDateMsg = stringResource(R.string.up_to_date)
    val updateAvailMsg = stringResource(R.string.update_available)
    val updateErrMsg = stringResource(R.string.update_error)
    val shaOkMsg = stringResource(R.string.sha_verified)
    val shaFailMsg = stringResource(R.string.sha_mismatch)

    val q = search.trim().lowercase()
    fun matches(vararg keywords: String): Boolean =
        q.isBlank() || keywords.any { it.lowercase().contains(q) }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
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
                Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineSmall)
            }

            // Live search bar
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                placeholder = { Text(stringResource(R.string.settings_search_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.widthIn(max = 780.dp).fillMaxWidth()
                ) {
                    // 1. Appearance & Personalization
                    if (matches("appearance", "language", "theme", "dark", "light", "grayscale", "e-ink", "homepage", "photo", "tab bar", "zoom", "font")) {
                        SettingsGroupCard(title = stringResource(R.string.appearance_section)) {
                            Text(stringResource(R.string.language), style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(settings.languageTag == "en", { onLanguageChange("en") }, { Text("English") })
                                FilterChip(settings.languageTag == "hi", { onLanguageChange("hi") }, { Text("हिन्दी") })
                                FilterChip(settings.languageTag == "sa", { onLanguageChange("sa") }, { Text("संस्कृतम्") })
                            }
                            HorizontalDivider()
                            Text(stringResource(R.string.theme_mode), style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(settings.themeMode == ThemeMode.SYSTEM, { onUpdateSettings { it.copy(themeMode = ThemeMode.SYSTEM) } }, { Text(stringResource(R.string.theme_system)) })
                                FilterChip(settings.themeMode == ThemeMode.LIGHT, { onUpdateSettings { it.copy(themeMode = ThemeMode.LIGHT) } }, { Text(stringResource(R.string.theme_light)) })
                                FilterChip(settings.themeMode == ThemeMode.DARK, { onUpdateSettings { it.copy(themeMode = ThemeMode.DARK) } }, { Text(stringResource(R.string.theme_dark)) })
                            }
                            SettingsSwitchItem(
                                label = stringResource(R.string.grayscale_mode),
                                checked = settings.grayscaleMode,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(grayscaleMode = v) } }
                            )
                            if (settings.grayscaleMode) {
                                SettingsSwitchItem(
                                    label = stringResource(R.string.eink_contrast_mode),
                                    checked = settings.eInkContrastMode,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(eInkContrastMode = v) } }
                                )
                            }
                            HorizontalDivider()
                            SettingsNavRow(
                                icon = Icons.Outlined.Palette,
                                title = stringResource(R.string.themes_and_tab_bar),
                                subtitle = stringResource(R.string.tab_bar_bg_hint),
                                onClick = onOpenThemesSheet
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onPickTabBarImage) {
                                    Icon(Icons.Outlined.Image, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.tab_bar_bg_choose))
                                }
                                if (!settings.tabBarBgImagePath.isNullOrBlank()) {
                                    TextButton(onClick = onResetTabBarImage) {
                                        Icon(Icons.Outlined.Restore, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.tab_bar_bg_reset))
                                    }
                                }
                            }
                            HorizontalDivider()
                            Text(stringResource(R.string.customize_homepage), fontWeight = FontWeight.SemiBold)
                            SettingsSwitchItem(
                                label = stringResource(R.string.show_quick_links),
                                checked = settings.showQuickLinks,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(showQuickLinks = v) } }
                            )
                            Text(stringResource(R.string.home_photo_title), style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onPickHomePhoto) {
                                    Icon(Icons.Outlined.Image, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(if (settings.homePhotoPath.isNullOrBlank()) R.string.home_photo_choose else R.string.home_photo_change))
                                }
                                if (!settings.homePhotoPath.isNullOrBlank() || settings.homePhotoDisabled) {
                                    TextButton(onClick = onResetHomePhoto) {
                                        Icon(Icons.Outlined.Restore, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.home_photo_remove))
                                    }
                                }
                                if (!settings.homePhotoDisabled) {
                                    TextButton(onClick = { onUpdateSettings { it.copy(homePhotoDisabled = true) } }) {
                                        Text(stringResource(R.string.home_photo_hide))
                                    }
                                }
                            }
                            if (!settings.homePhotoDisabled) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(settings.homePhotoScale == HomepagePhotoScale.FIT, { onUpdateSettings { it.copy(homePhotoScale = HomepagePhotoScale.FIT) } }, { Text(stringResource(R.string.home_photo_fit)) })
                                    FilterChip(settings.homePhotoScale == HomepagePhotoScale.FILL, { onUpdateSettings { it.copy(homePhotoScale = HomepagePhotoScale.FILL) } }, { Text(stringResource(R.string.home_photo_fill)) })
                                    FilterChip(settings.homePhotoStyle == HomepagePhotoStyle.ROUNDED_CARD, { onUpdateSettings { it.copy(homePhotoStyle = HomepagePhotoStyle.ROUNDED_CARD) } }, { Text(stringResource(R.string.home_photo_rounded)) })
                                    FilterChip(settings.homePhotoStyle == HomepagePhotoStyle.EDGE_TO_EDGE, { onUpdateSettings { it.copy(homePhotoStyle = HomepagePhotoStyle.EDGE_TO_EDGE) } }, { Text(stringResource(R.string.home_photo_edge)) })
                                }
                                Text("${stringResource(R.string.home_photo_dim)}: ${(settings.homePhotoDimAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = settings.homePhotoDimAlpha,
                                    onValueChange = { v -> onUpdateSettings { it.copy(homePhotoDimAlpha = v) } },
                                    valueRange = 0f..0.80f
                                )
                                SettingsSwitchItem(
                                    label = stringResource(R.string.home_photo_sync_gray),
                                    checked = settings.homePhotoSyncGrayscale,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(homePhotoSyncGrayscale = v) } }
                                )
                            }
                            HorizontalDivider()
                            Text("${stringResource(R.string.default_page_zoom)}: ${settings.defaultZoomPercent}%", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = settings.defaultZoomPercent.toFloat(),
                                onValueChange = { v -> onUpdateSettings { it.copy(defaultZoomPercent = ((v / 5).toInt() * 5).coerceIn(50, 250)) } },
                                valueRange = 50f..250f
                            )
                            SettingsSwitchItem(
                                label = stringResource(R.string.force_enable_zoom),
                                checked = settings.forceEnableZoom,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(forceEnableZoom = v) } }
                            )
                        }
                    }

                    // 2. General
                    if (matches("general", "search", "desktop", "firefox", "engine", "homepage", "url")) {
                        SettingsGroupCard(title = stringResource(R.string.search_section)) {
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
                            HorizontalDivider()
                            SettingsSwitchItem(
                                label = stringResource(R.string.desktop_firefox_experience),
                                checked = settings.globalDesktopMode,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(globalDesktopMode = v) } }
                            )
                        }
                    }

                    // 3. Privacy, Security & VPN
                    if (matches("privacy", "security", "vpn", "orbot", "tor", "wireguard", "proxy", "tracking", "https", "doh", "dns", "webrtc", "purge", "delete")) {
                        SettingsGroupCard(title = stringResource(R.string.privacy_section)) {
                            SettingsNavRow(
                                icon = Icons.Outlined.Shield,
                                title = stringResource(R.string.vpn_title),
                                subtitle = vpnBadgeText,
                                onClick = onOpenVpnSheet
                            )
                            HorizontalDivider()
                            Text(stringResource(R.string.tracking_protection), style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(settings.trackingProtection == TrackingProtectionLevel.STRICT, { onUpdateSettings { it.copy(trackingProtection = TrackingProtectionLevel.STRICT) } }, { Text(stringResource(R.string.etp_strict)) })
                                FilterChip(settings.trackingProtection == TrackingProtectionLevel.STANDARD, { onUpdateSettings { it.copy(trackingProtection = TrackingProtectionLevel.STANDARD) } }, { Text(stringResource(R.string.etp_standard)) })
                                FilterChip(settings.trackingProtection == TrackingProtectionLevel.OFF, { onUpdateSettings { it.copy(trackingProtection = TrackingProtectionLevel.OFF) } }, { Text(stringResource(R.string.etp_off)) })
                            }
                            SettingsSwitchItem(stringResource(R.string.https_only), settings.httpsOnly) { v -> onUpdateSettings { it.copy(httpsOnly = v) } }
                            SettingsSwitchItem(stringResource(R.string.webrtc_hardening), settings.webRtcHardening) { v -> onUpdateSettings { it.copy(webRtcHardening = v) } }
                            Text(stringResource(R.string.doh_mode), style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(settings.dohMode == DoHMode.OFF, { onUpdateSettings { it.copy(dohMode = DoHMode.OFF) } }, { Text(stringResource(R.string.doh_off)) })
                                FilterChip(settings.dohMode == DoHMode.INCREASED, { onUpdateSettings { it.copy(dohMode = DoHMode.INCREASED) } }, { Text(stringResource(R.string.doh_increased)) })
                                FilterChip(settings.dohMode == DoHMode.MAX, { onUpdateSettings { it.copy(dohMode = DoHMode.MAX) } }, { Text(stringResource(R.string.doh_max)) })
                            }
                            SettingsSwitchItem(stringResource(R.string.delete_on_quit), settings.deleteOnQuit) { v -> onUpdateSettings { it.copy(deleteOnQuit = v) } }
                            OutlinedButton(onClick = onSessionPurge, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Outlined.DeleteForever, null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.session_purge), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    // 4. Advanced & Developer
                    if (matches("developer", "devtools", "extension", "xpi", "usb", "remote", "debug", "rdp", "crash")) {
                        SettingsGroupCard(title = stringResource(R.string.advanced_dev_section)) {
                            SettingsNavRow(Icons.Outlined.Extension, stringResource(R.string.extensions), stringResource(R.string.extensions_themes_subtitle), onOpenExtensionsSheet)
                            HorizontalDivider()
                            SettingsNavRow(Icons.Outlined.Code, stringResource(R.string.devtools), stringResource(R.string.devtools_subtitle_short), onOpenDevTools)
                            HorizontalDivider()
                            SettingsSwitchItem(
                                label = stringResource(R.string.devtools_remote_debug),
                                checked = settings.remoteDebuggingEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(remoteDebuggingEnabled = v) } }
                            )
                            Text(stringResource(R.string.devtools_remote_debug_desc), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // 5. About
                    if (matches("about", "version", "geckoview", "update", "license", "source", "github")) {
                        SettingsGroupCard(title = stringResource(R.string.updates_section)) {
                            Text("${stringResource(R.string.version_label)}: ${BuildConfig.VERSION_NAME}")
                            Text("${stringResource(R.string.geckoview_label)}: ${BuildConfig.GECKOVIEW_VERSION}")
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
                                            } else "$upToDateMsg (${info.tagName})"
                                        }.onFailure { updateStatus = updateErrMsg }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (checkingUpdate) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                else {
                                    Icon(Icons.Outlined.SystemUpdate, null)
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(stringResource(R.string.check_updates))
                            }
                            updateStatus?.let { msg ->
                                Text(msg, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            val rel = latestRelease
                            if (rel != null && rel.apkDownloadUrl != null && UpdateChecker.isNewerVersion(rel.version)) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            UpdateChecker.downloadAndVerifyApk(context, rel)
                                                .onSuccess { file -> onToast(shaOkMsg); UpdateChecker.launchApkInstaller(context, file) }
                                                .onFailure { onToast(shaFailMsg) }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(stringResource(R.string.download_and_verify)) }
                            }
                            HorizontalDivider()
                            Text(stringResource(R.string.brand_initiative), fontWeight = FontWeight.SemiBold)
                            Text("License: GNU AGPLv3 • Mozilla GeckoView: MPL-2.0", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onBack(); onOpenUrl(BuildConfig.OFFICIAL_PORTAL) }) {
                                    Icon(Icons.Outlined.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Shriradhakrishna Sarvam")
                                }
                                TextButton(onClick = { onBack(); onOpenUrl(BuildConfig.SOURCE_URL) }) {
                                    Icon(Icons.Outlined.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.source_code_label))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsSwitchItem(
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
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
