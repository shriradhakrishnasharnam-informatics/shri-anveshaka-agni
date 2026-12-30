/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class BrowserStore(context: Context) {

    private val prefs: SharedPreferences = run {
        val next = context.getSharedPreferences("shriradhakrishna_anveshaka_agni_prefs", Context.MODE_PRIVATE)
        if (next.all.isEmpty()) {
            val legacy = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            if (legacy.all.isNotEmpty()) {
                val ed = next.edit()
                legacy.all.forEach { (k, v) ->
                    when (v) {
                        is Boolean -> ed.putBoolean(k, v)
                        is Int -> ed.putInt(k, v)
                        is Long -> ed.putLong(k, v)
                        is Float -> ed.putFloat(k, v)
                        is String -> ed.putString(k, v)
                    }
                }
                ed.apply()
            }
        }
        next
    }

    companion object {
        private const val LEGACY_PREFS_NAME = "shri_anveshaka_agni_prefs"
    }

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<BrowserSettings> = _settings.asStateFlow()

    private val _bookmarks = MutableStateFlow(loadBookmarks())
    val bookmarks: StateFlow<List<Bookmark>> = _bookmarks.asStateFlow()

    private val _history = MutableStateFlow(loadHistory())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _downloads = MutableStateFlow(loadDownloads())
    val downloads: StateFlow<List<DownloadItem>> = _downloads.asStateFlow()

    private val _domainZoom = MutableStateFlow(loadIntMap("domain_zoom_json"))
    val domainZoom: StateFlow<Map<String, Int>> = _domainZoom.asStateFlow()

    private val _vpnSiteRules = MutableStateFlow(loadSiteVpnRules())
    val vpnSiteRules: StateFlow<Map<String, SiteVpnRule>> = _vpnSiteRules.asStateFlow()

    private fun loadSettings(): BrowserSettings {
        val rawHome = prefs.getString("homepage_url", BrowserTabState.ABOUT_HOME) ?: BrowserTabState.ABOUT_HOME
        val safeHome = if (rawHome == BrowserTabState.LEGACY_ABOUT_HOME || rawHome.isBlank()) {
            BrowserTabState.ABOUT_HOME
        } else rawHome
        val devMaster = prefs.getBoolean("developer_mode_enabled", false)
        return BrowserSettings(
            searchEngine = SearchEngine.fromId(prefs.getString("search_engine", "ddg").orEmpty()),
            customSearchUrl = prefs.getString("custom_search_url", "https://duckduckgo.com/?q=%s")
                ?: "https://duckduckgo.com/?q=%s",
            trackingProtection = TrackingProtectionLevel.fromId(
                prefs.getString("tracking_protection", "strict").orEmpty()
            ),
            httpsOnly = prefs.getBoolean("https_only", true),
            dohMode = DoHMode.fromId(prefs.getString("doh_mode", "increased").orEmpty()),
            dohPreset = DoHPreset.fromId(prefs.getString("doh_preset", "quad9").orEmpty()),
            dohUri = prefs.getString("doh_uri", "https://dns.quad9.net/dns-query")
                ?: "https://dns.quad9.net/dns-query",
            webRtcHardening = prefs.getBoolean("webrtc_hardening", true),
            globalDesktopMode = prefs.getBoolean("global_desktop_mode", false),
            grayscaleMode = prefs.getBoolean("grayscale_mode", false),
            eInkContrastMode = prefs.getBoolean("eink_contrast_mode", false),
            forceEnableZoom = prefs.getBoolean("force_enable_zoom", true),
            readerModeDefault = prefs.getBoolean("reader_mode_default", false),
            readerTheme = ReaderTheme.fromId(prefs.getString("reader_theme", "sepia").orEmpty()),
            readerFont = ReaderFont.fromId(prefs.getString("reader_font", "devanagari").orEmpty()),
            readerFontSizeSp = prefs.getInt("reader_font_size", 18).coerceIn(13, 30),
            readerLineHeightMultiplier = prefs.getFloat("reader_line_height", 1.65f).coerceIn(1.2f, 2.2f),
            readerMaxWidthDp = prefs.getInt("reader_max_width", 720).coerceIn(420, 1080),
            defaultZoomPercent = prefs.getInt("default_zoom_percent", 100).coerceIn(50, 300),
            themeMode = ThemeMode.fromId(prefs.getString("theme_mode", "dark").orEmpty()),
            remoteDebuggingEnabled = devMaster && prefs.getBoolean("remote_debugging_enabled", false),
            deleteOnQuit = prefs.getBoolean("delete_on_quit", false),
            languageTag = prefs.getString("language_tag", "en") ?: "en",
            showQuickLinks = prefs.getBoolean("show_quick_links", true),
            homepageUrl = safeHome,
            homepageWallpaperMode = HomepageWallpaperMode.fromId(
                prefs.getString("homepage_wallpaper_mode", "sanctuary").orEmpty()
            ),
            tabBarBgImagePath = prefs.getString("tab_bar_bg_image_path", null)?.takeIf { it.isNotBlank() },
            tabBarBgVersion = prefs.getLong("tab_bar_bg_version", 0L),
            tabBarBgDimAlpha = prefs.getFloat("tab_bar_bg_dim_alpha", 0.45f).coerceIn(0f, 0.90f),
            homePhotoPath = prefs.getString("home_photo_path", null)?.takeIf { it.isNotBlank() },
            homePhotoVersion = prefs.getLong("home_photo_version", 0L),
            homePhotoScale = HomepagePhotoScale.fromId(prefs.getString("home_photo_scale", "fit").orEmpty()),
            homePhotoStyle = HomepagePhotoStyle.fromId(prefs.getString("home_photo_style", "edge").orEmpty()),
            homePhotoDimAlpha = prefs.getFloat("home_photo_dim_alpha", 0f).coerceIn(0f, 0.80f),
            homePhotoSyncGrayscale = prefs.getBoolean("home_photo_sync_gray", true),
            homePhotoDisabled = prefs.getBoolean("home_photo_disabled", false),
            autoCloseTabs = prefs.getString("auto_close_tabs", "never") ?: "never",
            openOnHomepage = prefs.getBoolean("open_on_homepage", true),
            profileName = prefs.getString("profile_name", "Local Offline Vault") ?: "Local Offline Vault",
            toolbarPosition = ToolbarPosition.fromId(prefs.getString("toolbar_position", "bottom").orEmpty()),
            tabletTabStripEnabled = prefs.getBoolean("tablet_tab_strip_enabled", true),
            passwordsLocalEnabled = prefs.getBoolean("passwords_local_enabled", true),
            accessibilityFontScalePercent = prefs.getInt("accessibility_font_scale", 100).coerceIn(80, 160),
            notificationsAllowed = prefs.getBoolean("notifications_allowed", true),
            openLinksInApps = OpenLinksInApps.fromId(prefs.getString("open_links_in_apps", "ask").orEmpty()),
            downloadAskLocation = prefs.getBoolean("download_ask_location", false),
            remoteImprovementsEnabled = false,
            deleteOnQuitHistory = prefs.getBoolean("delete_on_quit_history", true),
            deleteOnQuitCookies = prefs.getBoolean("delete_on_quit_cookies", true),
            deleteOnQuitCache = prefs.getBoolean("delete_on_quit_cache", true),
            emailMasksEnabled = prefs.getBoolean("email_masks_enabled", false),
            paymentAutofillEnabled = prefs.getBoolean("payment_autofill_enabled", false),
            pageSummariesEnabled = prefs.getBoolean("page_summaries_enabled", false),
            aiControlsEnabled = prefs.getBoolean("ai_controls_enabled", false),
            privateScreenshotBlock = prefs.getBoolean("private_screenshot_block", true),
            developerModeEnabled = devMaster,
            allowInternalUrls = devMaster && prefs.getBoolean("allow_internal_urls", false),
            allowLocalXpiInstall = devMaster && prefs.getBoolean("allow_local_xpi_install", false),
            devtoolsMenuEnabled = devMaster && prefs.getBoolean("devtools_menu_enabled", false),
            customPrefsJson = prefs.getString("custom_prefs_json", "{}") ?: "{}",
            featureFlagsJson = prefs.getString("feature_flags_json", "{}") ?: "{}",
            vpnEnabled = prefs.getBoolean("vpn_enabled", false),
            vpnMode = VpnMode.fromId(prefs.getString("vpn_mode", "off").orEmpty()),
            vpnPreset = VpnProviderPreset.fromId(prefs.getString("vpn_preset", "orbot").orEmpty()),
            proxyProtocol = ProxyProtocol.fromId(prefs.getString("proxy_protocol", "socks").orEmpty()),
            proxyHost = prefs.getString("proxy_host", "") ?: "",
            proxyPort = prefs.getInt("proxy_port", 0),
            proxyUsername = prefs.getString("proxy_username", "") ?: "",
            proxyDns = prefs.getBoolean("proxy_dns", true)
        )
    }

    fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString("search_engine", next.searchEngine.id)
            .putString("custom_search_url", next.customSearchUrl)
            .putString("tracking_protection", next.trackingProtection.id)
            .putBoolean("https_only", next.httpsOnly)
            .putString("doh_mode", next.dohMode.id)
            .putString("doh_preset", next.dohPreset.id)
            .putString("doh_uri", next.dohUri)
            .putBoolean("webrtc_hardening", next.webRtcHardening)
            .putBoolean("global_desktop_mode", next.globalDesktopMode)
            .putBoolean("grayscale_mode", next.grayscaleMode)
            .putBoolean("eink_contrast_mode", next.eInkContrastMode)
            .putBoolean("force_enable_zoom", next.forceEnableZoom)
            .putBoolean("reader_mode_default", next.readerModeDefault)
            .putString("reader_theme", next.readerTheme.id)
            .putString("reader_font", next.readerFont.id)
            .putInt("reader_font_size", next.readerFontSizeSp.coerceIn(13, 30))
            .putFloat("reader_line_height", next.readerLineHeightMultiplier.coerceIn(1.2f, 2.2f))
            .putInt("reader_max_width", next.readerMaxWidthDp.coerceIn(420, 1080))
            .putInt("default_zoom_percent", next.defaultZoomPercent.coerceIn(50, 300))
            .putString("theme_mode", next.themeMode.id)
            .putBoolean("remote_debugging_enabled", next.developerModeEnabled && next.remoteDebuggingEnabled)
            .putBoolean("delete_on_quit", next.deleteOnQuit)
            .putString("language_tag", next.languageTag)
            .putBoolean("show_quick_links", next.showQuickLinks)
            .putString("homepage_url", next.homepageUrl)
            .putString("homepage_wallpaper_mode", next.homepageWallpaperMode.id)
            .putString("tab_bar_bg_image_path", next.tabBarBgImagePath)
            .putLong("tab_bar_bg_version", next.tabBarBgVersion)
            .putFloat("tab_bar_bg_dim_alpha", next.tabBarBgDimAlpha.coerceIn(0f, 0.90f))
            .putString("home_photo_path", next.homePhotoPath)
            .putLong("home_photo_version", next.homePhotoVersion)
            .putString("home_photo_scale", next.homePhotoScale.id)
            .putString("home_photo_style", next.homePhotoStyle.id)
            .putFloat("home_photo_dim_alpha", next.homePhotoDimAlpha.coerceIn(0f, 0.80f))
            .putBoolean("home_photo_sync_gray", next.homePhotoSyncGrayscale)
            .putBoolean("home_photo_disabled", next.homePhotoDisabled)
            .putString("auto_close_tabs", next.autoCloseTabs)
            .putBoolean("open_on_homepage", next.openOnHomepage)
            .putString("profile_name", next.profileName.ifBlank { "Local Offline Vault" })
            .putString("toolbar_position", next.toolbarPosition.id)
            .putBoolean("tablet_tab_strip_enabled", next.tabletTabStripEnabled)
            .putBoolean("passwords_local_enabled", next.passwordsLocalEnabled)
            .putInt("accessibility_font_scale", next.accessibilityFontScalePercent.coerceIn(80, 160))
            .putBoolean("notifications_allowed", next.notificationsAllowed)
            .putString("open_links_in_apps", next.openLinksInApps.id)
            .putBoolean("download_ask_location", next.downloadAskLocation)
            .putBoolean("remote_improvements_enabled", false)
            .putBoolean("delete_on_quit_history", next.deleteOnQuitHistory)
            .putBoolean("delete_on_quit_cookies", next.deleteOnQuitCookies)
            .putBoolean("delete_on_quit_cache", next.deleteOnQuitCache)
            .putBoolean("email_masks_enabled", next.emailMasksEnabled)
            .putBoolean("payment_autofill_enabled", next.paymentAutofillEnabled)
            .putBoolean("page_summaries_enabled", next.pageSummariesEnabled)
            .putBoolean("ai_controls_enabled", next.aiControlsEnabled)
            .putBoolean("private_screenshot_block", next.privateScreenshotBlock)
            .putBoolean("developer_mode_enabled", next.developerModeEnabled)
            .putBoolean("allow_internal_urls", next.developerModeEnabled && next.allowInternalUrls)
            .putBoolean("allow_local_xpi_install", next.developerModeEnabled && next.allowLocalXpiInstall)
            .putBoolean("devtools_menu_enabled", next.developerModeEnabled && next.devtoolsMenuEnabled)
            .putString("custom_prefs_json", next.customPrefsJson)
            .putString("feature_flags_json", next.featureFlagsJson)
            .putBoolean("vpn_enabled", next.vpnEnabled)
            .putString("vpn_mode", next.vpnMode.id)
            .putString("vpn_preset", next.vpnPreset.id)
            .putString("proxy_protocol", next.proxyProtocol.id)
            .putString("proxy_host", next.proxyHost)
            .putInt("proxy_port", next.proxyPort)
            .putString("proxy_username", next.proxyUsername)
            .putBoolean("proxy_dns", next.proxyDns)
            .apply()
    }

    // Per-domain zoom persistence
    fun setDomainZoom(host: String, percent: Int) {
        val clean = host.trim().lowercase()
        if (clean.isBlank()) return
        val next = _domainZoom.value.toMutableMap()
        if (percent == _settings.value.defaultZoomPercent) next.remove(clean)
        else next[clean] = percent.coerceIn(50, 300)
        _domainZoom.value = next
        val obj = JSONObject()
        next.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("domain_zoom_json", obj.toString()).apply()
    }

    fun getDomainZoom(host: String): Int =
        _domainZoom.value[host.trim().lowercase()] ?: _settings.value.defaultZoomPercent

    // Per-domain VPN rules
    fun setVpnSiteRule(host: String, rule: SiteVpnRule) {
        val clean = host.trim().lowercase()
        if (clean.isBlank()) return
        val next = _vpnSiteRules.value.toMutableMap()
        if (rule == SiteVpnRule.FOLLOW_GLOBAL) next.remove(clean) else next[clean] = rule
        _vpnSiteRules.value = next
        val obj = JSONObject()
        next.forEach { (k, v) -> obj.put(k, v.id) }
        prefs.edit().putString("vpn_site_rules_json", obj.toString()).apply()
    }

    fun getVpnSiteRule(host: String): SiteVpnRule =
        _vpnSiteRules.value[host.trim().lowercase()] ?: SiteVpnRule.FOLLOW_GLOBAL

    private fun loadIntMap(key: String): Map<String, Int> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val out = mutableMapOf<String, Int>()
            o.keys().forEach { k -> out[k] = o.optInt(k, 100) }
            out
        }.getOrDefault(emptyMap())
    }

    private fun loadSiteVpnRules(): Map<String, SiteVpnRule> {
        val raw = prefs.getString("vpn_site_rules_json", null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val out = mutableMapOf<String, SiteVpnRule>()
            o.keys().forEach { k -> out[k] = SiteVpnRule.fromId(o.optString(k)) }
            out
        }.getOrDefault(emptyMap())
    }

    private fun loadBookmarks(): List<Bookmark> {
        val raw = prefs.getString("bookmarks_json", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                Bookmark(
                    title = "Shriradhakrishnasharnam Informatics",
                    url = "https://shriradhakrishnasharnam-informatics.github.io/"
                ),
                Bookmark(
                    title = "WebExtension Themes (AMO)",
                    url = "https://addons.mozilla.org/en-US/firefox/themes/"
                ),
                Bookmark(
                    title = "WebExtension Add-ons (AMO)",
                    url = "https://addons.mozilla.org/en-US/firefox/extensions/"
                ),
                Bookmark(
                    title = "DuckDuckGo Privacy Search",
                    url = "https://duckduckgo.com/"
                )
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val o = arr.getJSONObject(idx)
                Bookmark(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    url = o.optString("url"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistBookmarks(list: List<Bookmark>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject()
                    .put("id", b.id)
                    .put("title", b.title)
                    .put("url", b.url)
                    .put("createdAt", b.createdAt)
            )
        }
        prefs.edit().putString("bookmarks_json", arr.toString()).apply()
    }

    fun addBookmark(title: String, url: String) {
        if (url.isBlank() || url == BrowserTabState.ABOUT_HOME) return
        val existing = _bookmarks.value.filterNot { it.url == url }
        val next = listOf(Bookmark(title = title.ifBlank { url }, url = url)) + existing
        _bookmarks.value = next
        persistBookmarks(next)
    }

    fun removeBookmark(id: String) {
        val next = _bookmarks.value.filterNot { it.id == id }
        _bookmarks.value = next
        persistBookmarks(next)
    }

    fun isBookmarked(url: String): Boolean = _bookmarks.value.any { it.url == url }

    fun exportBookmarksJson(): String {
        val root = JSONObject()
        root.put("app", "Shriradhakrishna Anveshaka Agni")
        root.put("exportedAt", System.currentTimeMillis())
        val s = _settings.value
        root.put(
            "settings",
            JSONObject()
                .put("profileName", s.profileName)
                .put("languageTag", s.languageTag)
                .put("themeMode", s.themeMode.id)
                .put("searchEngine", s.searchEngine.id)
                .put("trackingProtection", s.trackingProtection.id)
                .put("toolbarPosition", s.toolbarPosition.id)
                .put("homepageWallpaperMode", s.homepageWallpaperMode.id)
                .put("defaultZoomPercent", s.defaultZoomPercent)
                .put("autoCloseTabs", s.autoCloseTabs)
                .put("openLinksInApps", s.openLinksInApps.id)
        )
        val arr = JSONArray()
        _bookmarks.value.forEach { b ->
            arr.put(
                JSONObject()
                    .put("id", b.id)
                    .put("title", b.title)
                    .put("url", b.url)
                    .put("createdAt", b.createdAt)
            )
        }
        root.put("bookmarks", arr)
        return root.toString(2)
    }

    fun importBookmarksJson(raw: String): Int {
        val trimmed = raw.trim()
        val rootObj = runCatching {
            if (!trimmed.startsWith("[")) JSONObject(trimmed) else null
        }.getOrNull()
        rootObj?.optJSONObject("settings")?.let { so ->
            updateSettings { cur ->
                cur.copy(
                    profileName = so.optString("profileName", cur.profileName).ifBlank { cur.profileName },
                    languageTag = so.optString("languageTag", cur.languageTag).ifBlank { cur.languageTag },
                    themeMode = ThemeMode.fromId(so.optString("themeMode", cur.themeMode.id)),
                    searchEngine = SearchEngine.fromId(so.optString("searchEngine", cur.searchEngine.id)),
                    trackingProtection = TrackingProtectionLevel.fromId(so.optString("trackingProtection", cur.trackingProtection.id)),
                    toolbarPosition = ToolbarPosition.fromId(so.optString("toolbarPosition", cur.toolbarPosition.id)),
                    homepageWallpaperMode = HomepageWallpaperMode.fromId(so.optString("homepageWallpaperMode", cur.homepageWallpaperMode.id)),
                    defaultZoomPercent = so.optInt("defaultZoomPercent", cur.defaultZoomPercent).coerceIn(50, 300),
                    autoCloseTabs = so.optString("autoCloseTabs", cur.autoCloseTabs).ifBlank { cur.autoCloseTabs },
                    openLinksInApps = OpenLinksInApps.fromId(so.optString("openLinksInApps", cur.openLinksInApps.id))
                )
            }
        }
        val arr = runCatching {
            if (trimmed.startsWith("[")) JSONArray(trimmed)
            else rootObj?.optJSONArray("bookmarks")
        }.getOrNull() ?: return 0

        val current = _bookmarks.value.toMutableList()
        var added = 0
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val url = o.optString("url").trim()
            if (url.isBlank() || current.any { it.url == url }) continue
            current.add(
                0,
                Bookmark(
                    title = o.optString("title").ifBlank { url },
                    url = url,
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
            added++
        }
        _bookmarks.value = current
        persistBookmarks(current)
        return added
    }

    private fun loadHistory(): List<HistoryEntry> {
        val raw = prefs.getString("history_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HistoryEntry(
                    title = o.optString("title"),
                    url = o.optString("url"),
                    visitedAt = o.optLong("visitedAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun recordHistory(title: String, url: String) {
        if (url.isBlank() || url.startsWith("about:") || url.startsWith("moz-extension:")) return
        val next = (listOf(HistoryEntry(title.ifBlank { url }, url)) +
            _history.value.filterNot { it.url == url }).take(250)
        _history.value = next
        val arr = JSONArray()
        next.forEach { h ->
            arr.put(JSONObject().put("title", h.title).put("url", h.url).put("visitedAt", h.visitedAt))
        }
        prefs.edit().putString("history_json", arr.toString()).apply()
    }

    fun clearHistory() {
        _history.value = emptyList()
        prefs.edit().remove("history_json").apply()
    }

    private fun loadDownloads(): List<DownloadItem> {
        val raw = prefs.getString("downloads_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DownloadItem(
                    id = o.optLong("id"),
                    fileName = o.optString("fileName"),
                    url = o.optString("url"),
                    mimeType = o.optString("mimeType"),
                    startedAt = o.optLong("startedAt"),
                    status = o.optString("status", "Started")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addDownload(item: DownloadItem) {
        val next = (listOf(item) + _downloads.value).take(100)
        _downloads.value = next
        persistDownloads(next)
    }

    fun removeDownload(id: Long) {
        val next = _downloads.value.filterNot { it.id == id }
        _downloads.value = next
        persistDownloads(next)
    }

    private fun persistDownloads(list: List<DownloadItem>) {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("fileName", d.fileName)
                    .put("url", d.url)
                    .put("mimeType", d.mimeType)
                    .put("startedAt", d.startedAt)
                    .put("status", d.status)
            )
        }
        prefs.edit().putString("downloads_json", arr.toString()).apply()
    }
}
