/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Https
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Launch
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.BuildConfig
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.R
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserSettings
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DoHMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DoHPreset
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.HomepageWallpaperMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.OpenLinksInApps
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.SearchEngine
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ThemeMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ToolbarPosition
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.TrackingProtectionLevel
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.UpdateReleaseInfo
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.updater.UpdateChecker
import kotlinx.coroutines.launch

/**
 * Full-screen Material 3 Settings hierarchy for Shriradhakrishna Anveshaka Agni:
 * Local Vault Header -> General -> Privacy and security -> Advanced -> About.
 * Zero proprietary browser branding, zero cloud telemetry, zero account lock-in.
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
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onPickTabBarImage: () -> Unit,
    onResetTabBarImage: () -> Unit,
    onPickHomePhoto: () -> Unit,
    onResetHomePhoto: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSessionPurge: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var searchExpanded by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var showDeveloperScreen by remember { mutableStateOf(false) }
    var showAboutScreen by remember { mutableStateOf(false) }
    var showProfileEditDialog by remember { mutableStateOf(false) }
    var profileDraft by remember(settings.profileName) { mutableStateOf(settings.profileName) }
    var infoDialogPair by remember { mutableStateOf<Pair<String, String>?>(null) }

    BackHandler {
        when {
            infoDialogPair != null -> infoDialogPair = null
            showProfileEditDialog -> showProfileEditDialog = false
            showDeveloperScreen -> showDeveloperScreen = false
            showAboutScreen -> showAboutScreen = false
            else -> onBack()
        }
    }

    if (showDeveloperScreen) {
        DeveloperSettingsScreen(
            settings = settings,
            onBack = { showDeveloperScreen = false },
            onUpdateSettings = onUpdateSettings,
            onOpenInternalUrl = { url ->
                showDeveloperScreen = false
                onBack()
                onOpenUrl(url)
            },
            onOpenDevTools = {
                showDeveloperScreen = false
                onBack()
                onOpenDevTools()
            }
        )
        return
    }

    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val orgLogoRes = when {
        settings.grayscaleMode && isDark -> R.drawable.org_logo_mono_dark
        settings.grayscaleMode -> R.drawable.org_logo_mono
        isDark -> R.drawable.org_logo_dark
        else -> R.drawable.org_logo_light
    }

    if (showAboutScreen) {
        AboutScreen(
            orgLogoRes = orgLogoRes,
            grayscale = settings.grayscaleMode,
            onBack = { showAboutScreen = false },
            onOpenUrl = { url ->
                showAboutScreen = false
                onBack()
                onOpenUrl(url)
            },
            onToast = onToast
        )
        return
    }

    val q = search.trim().lowercase()
    fun matches(vararg keywords: String): Boolean =
        q.isBlank() || keywords.any { it.lowercase().contains(q) }

    val openDefaultApps: () -> Unit = {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                })
            }.onFailure { err -> onToast("Cannot open system settings: ${err.message}") }
        }
    }

    val openAppSettings: () -> Unit = {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }.onFailure { err -> onToast("Cannot open app settings: ${err.message}") }
    }

    val openAppNotifications: () -> Unit = {
        runCatching {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure { openAppSettings() }
    }

    val siteSettingsBody = stringResource(R.string.site_settings_desc)
    val siteSettingsTitle = stringResource(R.string.site_settings_label)
    val dataCollectionTitle = stringResource(R.string.data_collection_label)
    val dataCollectionBody = stringResource(R.string.data_collection_desc)
    val labsTitle = stringResource(R.string.labs_full_title)
    val labsBody = stringResource(R.string.labs_full_desc)
    val remoteImproveTitle = stringResource(R.string.remote_improvements_label)
    val remoteImproveBody = stringResource(R.string.remote_improvements_desc)

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar: <- Settings  [Search]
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
                Text(
                    stringResource(R.string.settings),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (searchExpanded && search.isNotEmpty()) search = ""
                    searchExpanded = !searchExpanded
                }) {
                    Icon(
                        if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.search)
                    )
                }
            }

            AnimatedVisibility(visible = searchExpanded) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    placeholder = { Text(stringResource(R.string.settings_search_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxWidth()) {

                    // PROFILE / LOCAL OFFLINE VAULT HEADER
                    if (matches("profile", "vault", "backup", "account", "local", "export", "import", "json")) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                    ) {
                                        Icon(
                                            Icons.Outlined.AccountCircle,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            settings.profileName.ifBlank { stringResource(R.string.local_profile_header) },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            stringResource(R.string.local_profile_desc),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        profileDraft = settings.profileName
                                        showProfileEditDialog = true
                                    }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.local_profile_edit))
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = onExportBackup) {
                                        Icon(Icons.Outlined.Upload, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.export_backup))
                                    }
                                    OutlinedButton(onClick = onImportBackup) {
                                        Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.import_backup))
                                    }
                                }
                            }
                        }
                    }

                    // 1. GENERAL
                    val showGeneral = matches(
                        "general", "search", "engine", "tabs", "strip", "homepage", "customise", "customize",
                        "wallpaper", "sanctuary", "minimal", "theme", "toolbar", "dark", "light", "grayscale",
                        "e-ink", "passwords", "email", "masks", "payment", "accessibility", "font", "zoom",
                        "reader", "language", "hindi", "sanskrit", "summaries", "ai", "default", "browser"
                    )
                    if (showGeneral) {
                        SettingsSectionHeader(stringResource(R.string.general_section))

                        if (matches("general", "search", "engine", "duckduckgo", "startpage", "wikipedia", "custom")) {
                            SettingsExpandableGroup(
                                icon = Icons.Outlined.Search,
                                title = stringResource(R.string.search),
                                subtitle = settings.searchEngine.label
                            ) {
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
                            }
                        }

                        if (matches("general", "tabs", "close", "inactive", "strip", "tablet")) {
                            val tabLabel = when (settings.autoCloseTabs) {
                                "1d" -> "1 day"
                                "1w" -> "1 week"
                                "1m" -> "1 month"
                                else -> "Never"
                            }
                            SettingsExpandableGroup(
                                icon = Icons.Outlined.Tab,
                                title = stringResource(R.string.tabs_section),
                                subtitle = "${stringResource(R.string.auto_close_tabs_label)}: $tabLabel"
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("never" to "Never", "1d" to "1 day", "1w" to "1 week", "1m" to "1 month").forEach { (id, lbl) ->
                                        FilterChip(
                                            selected = settings.autoCloseTabs == id,
                                            onClick = { onUpdateSettings { it.copy(autoCloseTabs = id) } },
                                            label = { Text(lbl) }
                                        )
                                    }
                                }
                                SettingsSwitchItem(
                                    label = stringResource(R.string.tablet_tab_strip),
                                    checked = settings.tabletTabStripEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(tabletTabStripEnabled = v) } }
                                )
                                SettingsSwitchItem(
                                    label = stringResource(R.string.desktop_experience_label),
                                    checked = settings.globalDesktopMode,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(globalDesktopMode = v) } }
                                )
                            }
                        }

                        if (matches("general", "homepage", "home", "quick", "links", "startup")) {
                            SettingsExpandableGroup(
                                icon = Icons.Outlined.Home,
                                title = stringResource(R.string.homepage_section),
                                subtitle = stringResource(if (settings.openOnHomepage) R.string.homepage_open_home else R.string.homepage_open_last)
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = settings.openOnHomepage,
                                        onClick = { onUpdateSettings { it.copy(openOnHomepage = true) } },
                                        label = { Text(stringResource(R.string.homepage_open_home)) }
                                    )
                                    FilterChip(
                                        selected = !settings.openOnHomepage,
                                        onClick = { onUpdateSettings { it.copy(openOnHomepage = false) } },
                                        label = { Text(stringResource(R.string.homepage_open_last)) }
                                    )
                                }
                                SettingsSwitchItem(
                                    label = stringResource(R.string.show_quick_links),
                                    checked = settings.showQuickLinks,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showQuickLinks = v) } }
                                )
                            }
                        }

                        if (matches("general", "customise", "customize", "theme", "dark", "light", "grayscale", "e-ink", "toolbar", "wallpaper", "sanctuary", "minimal", "custom")) {
                            val modeSub = when (settings.themeMode) {
                                ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                                ThemeMode.DARK -> stringResource(R.string.theme_dark)
                                ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                            }
                            SettingsExpandableGroup(
                                icon = Icons.Outlined.Palette,
                                title = stringResource(R.string.customise_section),
                                subtitle = "$modeSub • ${stringResource(R.string.home_photo_title)}"
                            ) {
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
                                Text(stringResource(R.string.toolbar_position_label), style = MaterialTheme.typography.labelMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = settings.toolbarPosition == ToolbarPosition.TOP,
                                        onClick = { onUpdateSettings { it.copy(toolbarPosition = ToolbarPosition.TOP) } },
                                        label = { Text(stringResource(R.string.toolbar_top)) }
                                    )
                                    FilterChip(
                                        selected = settings.toolbarPosition == ToolbarPosition.BOTTOM,
                                        onClick = { onUpdateSettings { it.copy(toolbarPosition = ToolbarPosition.BOTTOM) } },
                                        label = { Text(stringResource(R.string.toolbar_bottom)) }
                                    )
                                }
                                HorizontalDivider()
                                Text(stringResource(R.string.home_wallpaper_mode_label), style = MaterialTheme.typography.labelMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = settings.homepageWallpaperMode == HomepageWallpaperMode.SANCTUARY,
                                        onClick = { onUpdateSettings { it.copy(homepageWallpaperMode = HomepageWallpaperMode.SANCTUARY, homePhotoDisabled = false) } },
                                        label = { Text(stringResource(R.string.wallpaper_sanctuary)) }
                                    )
                                    FilterChip(
                                        selected = settings.homepageWallpaperMode == HomepageWallpaperMode.MINIMAL,
                                        onClick = { onUpdateSettings { it.copy(homepageWallpaperMode = HomepageWallpaperMode.MINIMAL, homePhotoDisabled = true) } },
                                        label = { Text(stringResource(R.string.wallpaper_minimal)) }
                                    )
                                    FilterChip(
                                        selected = settings.homepageWallpaperMode == HomepageWallpaperMode.CUSTOM,
                                        onClick = {
                                            onUpdateSettings { it.copy(homepageWallpaperMode = HomepageWallpaperMode.CUSTOM, homePhotoDisabled = false) }
                                            if (settings.homePhotoPath.isNullOrBlank()) onPickHomePhoto()
                                        },
                                        label = { Text(stringResource(R.string.wallpaper_custom)) }
                                    )
                                }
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
                                }
                                if (settings.homepageWallpaperMode != HomepageWallpaperMode.MINIMAL && !settings.homePhotoDisabled) {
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
                                SettingsNavRow(
                                    icon = Icons.Outlined.Tune,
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
                            }
                        }

                        if (matches("general", "passwords", "autofill", "local")) {
                            SettingsFlatSwitchRow(
                                icon = Icons.Outlined.Key,
                                title = stringResource(R.string.passwords_label),
                                subtitle = stringResource(R.string.passwords_local_desc),
                                checked = settings.passwordsLocalEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(passwordsLocalEnabled = v) } }
                            )
                        }

                        if (matches("general", "email", "masks", "alias", "privacy")) {
                            SettingsFlatSwitchRow(
                                icon = Icons.Outlined.MailOutline,
                                title = stringResource(R.string.email_masks_label),
                                subtitle = stringResource(R.string.email_masks_desc),
                                checked = settings.emailMasksEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(emailMasksEnabled = v) } }
                            )
                        }

                        if (matches("general", "payment", "methods", "autofill")) {
                            SettingsFlatSwitchRow(
                                icon = Icons.Outlined.CreditCard,
                                title = stringResource(R.string.payment_autofill_label),
                                subtitle = stringResource(R.string.payment_autofill_desc),
                                checked = settings.paymentAutofillEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(paymentAutofillEnabled = v) } }
                            )
                        }

                        if (matches("general", "accessibility", "font", "zoom", "reader")) {
                            SettingsExpandableGroup(
                                icon = Icons.Outlined.AccessibilityNew,
                                title = stringResource(R.string.accessibility_section),
                                subtitle = "${stringResource(R.string.font_scale_label)}: ${settings.accessibilityFontScalePercent}%"
                            ) {
                                Text("${stringResource(R.string.font_scale_label)}: ${settings.accessibilityFontScalePercent}%", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = settings.accessibilityFontScalePercent.toFloat(),
                                    onValueChange = { v -> onUpdateSettings { it.copy(accessibilityFontScalePercent = ((v / 5).toInt() * 5).coerceIn(80, 160)) } },
                                    valueRange = 80f..160f
                                )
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
                                SettingsSwitchItem(
                                    label = stringResource(R.string.reader_mode),
                                    checked = settings.readerModeDefault,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(readerModeDefault = v) } }
                                )
                            }
                        }

                        if (matches("general", "language", "hindi", "english", "sanskrit")) {
                            val langLbl = when (settings.languageTag) {
                                "hi" -> "हिन्दी"
                                "sa" -> "संस्कृतम्"
                                else -> "English"
                            }
                            SettingsExpandableGroup(
                                icon = Icons.Outlined.Language,
                                title = stringResource(R.string.language),
                                subtitle = langLbl
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(settings.languageTag == "hi", { onLanguageChange("hi") }, { Text("हिन्दी") })
                                    FilterChip(settings.languageTag == "en", { onLanguageChange("en") }, { Text("English") })
                                    FilterChip(settings.languageTag == "sa", { onLanguageChange("sa") }, { Text("संस्कृतम्") })
                                }
                            }
                        }

                        if (matches("general", "page", "summaries", "reader", "outline")) {
                            SettingsFlatSwitchRow(
                                icon = Icons.Outlined.Summarize,
                                title = stringResource(R.string.page_summaries_label),
                                subtitle = stringResource(R.string.page_summaries_desc),
                                checked = settings.pageSummariesEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(pageSummariesEnabled = v) } }
                            )
                        }

                        if (matches("general", "ai", "controls", "local", "endpoint")) {
                            SettingsFlatSwitchRow(
                                icon = Icons.Outlined.AutoAwesome,
                                title = stringResource(R.string.ai_controls_label),
                                subtitle = stringResource(R.string.ai_controls_desc),
                                checked = settings.aiControlsEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(aiControlsEnabled = v) } }
                            )
                        }

                        if (matches("general", "default", "browser", "set")) {
                            SettingsFlatNavRow(
                                icon = Icons.Outlined.Launch,
                                title = stringResource(R.string.set_default_browser),
                                subtitle = stringResource(R.string.set_default_browser_desc),
                                onClick = openDefaultApps
                            )
                        }

                        SectionDivider()
                    }

                    // 2. PRIVACY AND SECURITY
                    val showPrivacy = matches(
                        "privacy", "security", "private", "screenshot", "https", "doh", "dns",
                        "tracking", "etp", "webrtc", "vpn", "orbot", "tor", "wireguard", "proxy",
                        "site", "settings", "delete", "purge", "quit", "notifications", "data", "collection", "telemetry"
                    )
                    if (showPrivacy) {
                        SettingsSectionHeader(stringResource(R.string.privacy_section))

                        if (matches("privacy", "private", "browsing", "screenshot")) {
                            SettingsFlatSwitchRow(
                                icon = Icons.Outlined.VisibilityOff,
                                title = stringResource(R.string.private_browsing_section),
                                subtitle = stringResource(R.string.private_screenshot_block),
                                checked = settings.privateScreenshotBlock,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(privateScreenshotBlock = v) } }
                            )
                        }

                        if (matches("privacy", "https", "tls", "only")) {
                            SettingsFlatSwitchRow(
                                icon = Icons.Outlined.Https,
                                title = stringResource(R.string.https_only),
                                subtitle = stringResource(R.string.https_only_desc),
                                checked = settings.httpsOnly,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(httpsOnly = v) } }
                            )
                        }

                        if (matches("privacy", "dns", "doh", "quad9", "cloudflare", "mullvad", "nextdns")) {
                            val dohSub = when (settings.dohMode) {
                                DoHMode.OFF -> stringResource(R.string.doh_off)
                                DoHMode.INCREASED -> stringResource(R.string.doh_increased)
                                DoHMode.MAX -> stringResource(R.string.doh_max)
                            }
                            SettingsExpandableGroup(
                                icon = Icons.Outlined.Dns,
                                title = stringResource(R.string.doh_mode),
                                subtitle = dohSub
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(settings.dohMode == DoHMode.OFF, { onUpdateSettings { it.copy(dohMode = DoHMode.OFF) } }, { Text(stringResource(R.string.doh_off)) })
                                    FilterChip(settings.dohMode == DoHMode.INCREASED, { onUpdateSettings { it.copy(dohMode = DoHMode.INCREASED) } }, { Text(stringResource(R.string.doh_increased)) })
                                    FilterChip(settings.dohMode == DoHMode.MAX, { onUpdateSettings { it.copy(dohMode = DoHMode.MAX) } }, { Text(stringResource(R.string.doh_max)) })
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DoHPreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = settings.dohPreset == preset,
                                            onClick = {
                                                onUpdateSettings {
                                                    if (preset == DoHPreset.CUSTOM) it.copy(dohPreset = preset)
                                                    else it.copy(dohPreset = preset, dohUri = preset.uri)
                                                }
                                            },
                                            label = { Text(preset.label) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = settings.dohUri,
                                    onValueChange = { uri -> onUpdateSettings { it.copy(dohPreset = DoHPreset.CUSTOM, dohUri = uri) } },
                                    label = { Text(stringResource(R.string.doh_uri_hint)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (matches("privacy", "tracking", "protection", "etp", "webrtc")) {
                            val etpSub = when (settings.trackingProtection) {
                                TrackingProtectionLevel.STRICT -> stringResource(R.string.etp_strict)
                                TrackingProtectionLevel.STANDARD -> stringResource(R.string.etp_standard)
                                TrackingProtectionLevel.OFF -> stringResource(R.string.etp_off)
                            }
                            SettingsExpandableGroup(
                                icon = Icons.Outlined.Shield,
                                title = stringResource(R.string.tracking_protection),
                                subtitle = etpSub
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(settings.trackingProtection == TrackingProtectionLevel.STRICT, { onUpdateSettings { it.copy(trackingProtection = TrackingProtectionLevel.STRICT) } }, { Text(stringResource(R.string.etp_strict)) })
                                    FilterChip(settings.trackingProtection == TrackingProtectionLevel.STANDARD, { onUpdateSettings { it.copy(trackingProtection = TrackingProtectionLevel.STANDARD) } }, { Text(stringResource(R.string.etp_standard)) })
                                    FilterChip(settings.trackingProtection == TrackingProtectionLevel.OFF, { onUpdateSettings { it.copy(trackingProtection = TrackingProtectionLevel.OFF) } }, { Text(stringResource(R.string.etp_off)) })
                                }
                                SettingsSwitchItem(
                                    label = stringResource(R.string.webrtc_hardening),
                                    checked = settings.webRtcHardening,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(webRtcHardening = v) } }
                                )
                            }
                        }

                        if (matches("privacy", "vpn", "orbot", "tor", "wireguard", "proxy")) {
                            SettingsFlatNavRow(
                                icon = Icons.Outlined.Lock,
                                title = stringResource(R.string.vpn_title),
                                subtitle = vpnBadgeText,
                                onClick = onOpenVpnSheet
                            )
                        }

                        if (matches("privacy", "site", "permissions", "settings")) {
                            SettingsFlatNavRow(
                                icon = Icons.Outlined.Tune,
                                title = siteSettingsTitle,
                                subtitle = siteSettingsBody,
                                onClick = { infoDialogPair = siteSettingsTitle to siteSettingsBody }
                            )
                        }

                        if (matches("privacy", "delete", "browsing", "data", "purge", "cookies", "cache")) {
                            SettingsFlatNavRow(
                                icon = Icons.Outlined.DeleteForever,
                                title = stringResource(R.string.delete_browsing_data),
                                subtitle = stringResource(R.string.delete_browsing_data_desc),
                                onClick = onSessionPurge
                            )
                            SettingsExpandableGroup(
                                icon = Icons.Outlined.DeleteForever,
                                title = stringResource(R.string.delete_on_quit),
                                subtitle = if (settings.deleteOnQuit) stringResource(R.string.dev_status_enabled) else stringResource(R.string.etp_off)
                            ) {
                                SettingsSwitchItem(
                                    label = stringResource(R.string.delete_on_quit),
                                    checked = settings.deleteOnQuit,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(deleteOnQuit = v) } }
                                )
                                if (settings.deleteOnQuit) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = settings.deleteOnQuitHistory,
                                            onClick = { onUpdateSettings { it.copy(deleteOnQuitHistory = !it.deleteOnQuitHistory) } },
                                            label = { Text(stringResource(R.string.delete_data_history)) }
                                        )
                                        FilterChip(
                                            selected = settings.deleteOnQuitCookies,
                                            onClick = { onUpdateSettings { it.copy(deleteOnQuitCookies = !it.deleteOnQuitCookies) } },
                                            label = { Text(stringResource(R.string.delete_data_cookies)) }
                                        )
                                        FilterChip(
                                            selected = settings.deleteOnQuitCache,
                                            onClick = { onUpdateSettings { it.copy(deleteOnQuitCache = !it.deleteOnQuitCache) } },
                                            label = { Text(stringResource(R.string.delete_data_cache)) }
                                        )
                                    }
                                }
                            }
                        }

                        if (matches("privacy", "notifications", "alerts")) {
                            SettingsFlatNavRow(
                                icon = Icons.Outlined.Notifications,
                                title = stringResource(R.string.notifications_label),
                                subtitle = stringResource(R.string.notifications_desc),
                                onClick = openAppNotifications
                            )
                        }

                        if (matches("privacy", "data", "collection", "telemetry", "analytics", "pledge")) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { infoDialogPair = dataCollectionTitle to dataCollectionBody }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Outlined.DataUsage, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(dataCollectionTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Text(dataCollectionBody, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = false, onCheckedChange = null, enabled = false)
                            }
                        }

                        SectionDivider()
                    }

                    // 3. ADVANCED
                    val showAdvanced = matches(
                        "advanced", "extensions", "xpi", "links", "apps", "downloads", "labs",
                        "remote", "improvements", "developer", "devtools", "usb", "debug"
                    )
                    if (showAdvanced) {
                        SettingsSectionHeader(stringResource(R.string.advanced_dev_section))

                        if (matches("advanced", "extensions", "addons", "xpi")) {
                            SettingsFlatNavRow(
                                icon = Icons.Outlined.Extension,
                                title = stringResource(R.string.extensions),
                                subtitle = stringResource(R.string.extensions_themes_subtitle),
                                onClick = onOpenExtensionsSheet
                            )
                        }

                        if (matches("advanced", "open", "links", "apps", "external")) {
                            val linkSub = when (settings.openLinksInApps) {
                                OpenLinksInApps.ASK -> stringResource(R.string.open_links_ask)
                                OpenLinksInApps.ALWAYS -> stringResource(R.string.open_links_always)
                                OpenLinksInApps.NEVER -> stringResource(R.string.open_links_never)
                            }
                            SettingsExpandableGroup(
                                icon = Icons.AutoMirrored.Outlined.OpenInNew,
                                title = stringResource(R.string.open_links_in_apps),
                                subtitle = linkSub
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(settings.openLinksInApps == OpenLinksInApps.ASK, { onUpdateSettings { it.copy(openLinksInApps = OpenLinksInApps.ASK) } }, { Text(stringResource(R.string.open_links_ask)) })
                                    FilterChip(settings.openLinksInApps == OpenLinksInApps.ALWAYS, { onUpdateSettings { it.copy(openLinksInApps = OpenLinksInApps.ALWAYS) } }, { Text(stringResource(R.string.open_links_always)) })
                                    FilterChip(settings.openLinksInApps == OpenLinksInApps.NEVER, { onUpdateSettings { it.copy(openLinksInApps = OpenLinksInApps.NEVER) } }, { Text(stringResource(R.string.open_links_never)) })
                                }
                            }
                        }

                        if (matches("advanced", "downloads", "location", "settings")) {
                            SettingsExpandableGroup(
                                icon = Icons.Outlined.Download,
                                title = stringResource(R.string.download_settings_label),
                                subtitle = stringResource(R.string.download_settings_desc)
                            ) {
                                SettingsSwitchItem(
                                    label = stringResource(R.string.download_ask_location),
                                    checked = settings.downloadAskLocation,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(downloadAskLocation = v) } }
                                )
                            }
                        }

                        if (matches("advanced", "labs", "experimental", "agni")) {
                            SettingsFlatNavRow(
                                icon = Icons.Outlined.Science,
                                title = labsTitle,
                                subtitle = labsBody,
                                onClick = { infoDialogPair = labsTitle to labsBody }
                            )
                        }

                        if (matches("advanced", "remote", "improvements", "experiments")) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { infoDialogPair = remoteImproveTitle to remoteImproveBody }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Outlined.DataUsage, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(remoteImproveTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Text(remoteImproveBody, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = false, onCheckedChange = null, enabled = false)
                            }
                        }

                        if (matches("advanced", "developer", "devtools", "internal", "flags", "config")) {
                            SettingsFlatNavRow(
                                icon = Icons.Outlined.Code,
                                title = stringResource(R.string.developer_settings_title),
                                subtitle = if (settings.developerModeEnabled) stringResource(R.string.dev_status_enabled) else stringResource(R.string.dev_status_off),
                                onClick = { showDeveloperScreen = true }
                            )
                        }

                        if (matches("advanced", "remote", "usb", "debugging", "devtools")) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Usb,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (settings.developerModeEnabled) 1f else 0.45f),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        stringResource(R.string.remote_debugging_usb_label),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (settings.developerModeEnabled) 1f else 0.5f)
                                    )
                                    Text(
                                        if (settings.developerModeEnabled) stringResource(R.string.devtools_remote_debug_desc)
                                        else stringResource(R.string.dev_status_off),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (settings.developerModeEnabled) 1f else 0.5f)
                                    )
                                }
                                Switch(
                                    checked = settings.developerModeEnabled && settings.remoteDebuggingEnabled,
                                    enabled = settings.developerModeEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(remoteDebuggingEnabled = v) } }
                                )
                            }
                        }

                        SectionDivider()
                    }

                    // 4. ABOUT
                    if (matches("about", "version", "geckoview", "update", "license", "source", "github", "informatics")) {
                        SettingsSectionHeader(stringResource(R.string.about_title))
                        SettingsFlatNavRow(
                            icon = Icons.Outlined.Info,
                            title = "${stringResource(R.string.about_title)} ${stringResource(R.string.app_name)}",
                            subtitle = "${stringResource(R.string.version_label)} ${BuildConfig.VERSION_NAME} • ${stringResource(R.string.geckoview_label)} ${BuildConfig.GECKOVIEW_VERSION}",
                            onClick = { showAboutScreen = true }
                        )
                    }

                    if (!showGeneral && !showPrivacy && !showAdvanced && !matches("about", "version", "profile", "vault")) {
                        Text(
                            stringResource(R.string.no_settings_match),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(32.dp)
                        )
                    }

                    Spacer(Modifier.height(28.dp))
                }
            }
        }
    }

    if (showProfileEditDialog) {
        AlertDialog(
            onDismissRequest = { showProfileEditDialog = false },
            title = { Text(stringResource(R.string.local_profile_edit)) },
            text = {
                OutlinedTextField(
                    value = profileDraft,
                    onValueChange = { profileDraft = it },
                    label = { Text(stringResource(R.string.local_profile_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateSettings { it.copy(profileName = profileDraft.trim().ifBlank { "Local Offline Vault" }) }
                    showProfileEditDialog = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showProfileEditDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    infoDialogPair?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { infoDialogPair = null },
            title = { Text(title) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { infoDialogPair = null }) { Text(stringResource(R.string.close)) }
            }
        )
    }
}

/**
 * Clean-room dedicated About destination featuring the official
 * shriradhakrishna-anveshaka-agni-logo emblem, versions, updater,
 * licensing/privacy info, and theme-matched Shriradhakrishnasharnam Informatics footer.
 */
@Composable
private fun AboutScreen(
    orgLogoRes: Int,
    grayscale: Boolean,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var latestRelease by remember { mutableStateOf<UpdateReleaseInfo?>(null) }
    var detailDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val upToDateMsg = stringResource(R.string.up_to_date)
    val updateAvailMsg = stringResource(R.string.update_available)
    val updateErrMsg = stringResource(R.string.update_error)
    val shaOkMsg = stringResource(R.string.sha_verified)
    val shaFailMsg = stringResource(R.string.sha_mismatch)

    val privacyTitle = stringResource(R.string.about_privacy_notice)
    val privacyBody = stringResource(R.string.about_privacy_notice_body)
    val rightsTitle = stringResource(R.string.about_know_rights)
    val rightsBody = stringResource(R.string.about_know_rights_body)
    val licensingTitle = stringResource(R.string.about_licensing)
    val licensingBody = stringResource(R.string.about_licensing_body)
    val libsTitle = stringResource(R.string.about_libraries)
    val libsBody = stringResource(R.string.about_libraries_body)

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
                Text(stringResource(R.string.about_title), style = MaterialTheme.typography.headlineSmall)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_shriradhakrishna_agni_logo),
                        contentDescription = stringResource(R.string.app_name),
                        colorFilter = if (grayscale) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
                        modifier = Modifier.size(112.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.about_produced_by),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        stringResource(R.string.about_founder),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(20.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("${stringResource(R.string.version_label)}: ${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.SemiBold)
                            Text("${stringResource(R.string.geckoview_label)}: ${BuildConfig.GECKOVIEW_VERSION}", style = MaterialTheme.typography.bodyMedium)
                            Text("${stringResource(R.string.about_android_os)}: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", style = MaterialTheme.typography.bodyMedium)
                            Text("${stringResource(R.string.package_id_label)}: ${BuildConfig.APPLICATION_ID}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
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
                        Spacer(Modifier.height(6.dp))
                        Text(msg, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    val rel = latestRelease
                    if (rel != null && rel.apkDownloadUrl != null && UpdateChecker.isNewerVersion(rel.version)) {
                        Spacer(Modifier.height(8.dp))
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
                }

                HorizontalDivider(modifier = Modifier.widthIn(max = 680.dp))

                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    AboutLinkRow(stringResource(R.string.about_whats_new)) {
                        onOpenUrl("${BuildConfig.SOURCE_URL}/releases")
                    }
                    AboutLinkRow(stringResource(R.string.about_support)) {
                        onOpenUrl("${BuildConfig.SOURCE_URL}/issues")
                    }
                    AboutLinkRow(privacyTitle) {
                        detailDialog = privacyTitle to privacyBody
                    }
                    AboutLinkRow(rightsTitle) {
                        detailDialog = rightsTitle to rightsBody
                    }
                    AboutLinkRow(licensingTitle) {
                        detailDialog = licensingTitle to licensingBody
                    }
                    AboutLinkRow(libsTitle) {
                        detailDialog = libsTitle to libsBody
                    }
                    AboutLinkRow(stringResource(R.string.source_code_label)) {
                        onOpenUrl(BuildConfig.SOURCE_URL)
                    }
                    AboutLinkRow("Shriradhakrishna Sarvam") {
                        onOpenUrl(BuildConfig.SARVAM_URL)
                    }
                }

                Spacer(Modifier.height(24.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Image(
                        painter = painterResource(id = orgLogoRes),
                        contentDescription = "Shriradhakrishnasharnam Informatics",
                        modifier = Modifier.size(38.dp)
                    )
                    Column {
                        Text(stringResource(R.string.brand_initiative), fontWeight = FontWeight.SemiBold)
                        Text("GNU AGPL-3.0-or-later • GeckoView Engine: MPL-2.0", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    detailDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { detailDialog = null },
            title = { Text(title) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { detailDialog = null }) { Text(stringResource(R.string.close)) }
            }
        )
    }
}

@Composable
private fun AboutLinkRow(label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
}

@Composable
private fun SectionDivider() {
    Spacer(Modifier.height(6.dp))
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsExpandableGroup(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AnimatedVisibility(visible = expanded) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 52.dp, end = 16.dp, bottom = 10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsFlatNavRow(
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
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsFlatSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
