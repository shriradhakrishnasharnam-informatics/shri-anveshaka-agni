/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class BrowserStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("shri_anveshaka_agni_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<BrowserSettings> = _settings.asStateFlow()

    private val _bookmarks = MutableStateFlow(loadBookmarks())
    val bookmarks: StateFlow<List<Bookmark>> = _bookmarks.asStateFlow()

    private val _history = MutableStateFlow(loadHistory())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _downloads = MutableStateFlow(loadDownloads())
    val downloads: StateFlow<List<DownloadItem>> = _downloads.asStateFlow()

    private fun loadSettings(): BrowserSettings = BrowserSettings(
        searchEngine = SearchEngine.fromId(prefs.getString("search_engine", "ddg").orEmpty()),
        customSearchUrl = prefs.getString("custom_search_url", "https://duckduckgo.com/?q=%s")
            ?: "https://duckduckgo.com/?q=%s",
        trackingProtection = TrackingProtectionLevel.fromId(
            prefs.getString("tracking_protection", "strict").orEmpty()
        ),
        httpsOnly = prefs.getBoolean("https_only", true),
        dohMode = DoHMode.fromId(prefs.getString("doh_mode", "increased").orEmpty()),
        dohUri = prefs.getString("doh_uri", "https://dns.quad9.net/dns-query")
            ?: "https://dns.quad9.net/dns-query",
        webRtcHardening = prefs.getBoolean("webrtc_hardening", true),
        globalDesktopMode = prefs.getBoolean("global_desktop_mode", false),
        grayscaleMode = prefs.getBoolean("grayscale_mode", false),
        readerModeDefault = prefs.getBoolean("reader_mode_default", false),
        defaultZoomPercent = prefs.getInt("default_zoom_percent", 100),
        themeMode = ThemeMode.fromId(prefs.getString("theme_mode", "system").orEmpty()),
        remoteDebuggingEnabled = prefs.getBoolean("remote_debugging_enabled", false),
        languageTag = prefs.getString("language_tag", "en") ?: "en",
        tabBarBgImagePath = prefs.getString("tab_bar_bg_image_path", null)?.takeIf { it.isNotBlank() },
        tabBarBgVersion = prefs.getLong("tab_bar_bg_version", 0L),
        tabBarBgDimAlpha = prefs.getFloat("tab_bar_bg_dim_alpha", 0.45f).coerceIn(0f, 0.90f)
    )

    fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString("search_engine", next.searchEngine.id)
            .putString("custom_search_url", next.customSearchUrl)
            .putString("tracking_protection", next.trackingProtection.id)
            .putBoolean("https_only", next.httpsOnly)
            .putString("doh_mode", next.dohMode.id)
            .putString("doh_uri", next.dohUri)
            .putBoolean("webrtc_hardening", next.webRtcHardening)
            .putBoolean("global_desktop_mode", next.globalDesktopMode)
            .putBoolean("grayscale_mode", next.grayscaleMode)
            .putBoolean("reader_mode_default", next.readerModeDefault)
            .putInt("default_zoom_percent", next.defaultZoomPercent)
            .putString("theme_mode", next.themeMode.id)
            .putBoolean("remote_debugging_enabled", next.remoteDebuggingEnabled)
            .putString("language_tag", next.languageTag)
            .putString("tab_bar_bg_image_path", next.tabBarBgImagePath)
            .putLong("tab_bar_bg_version", next.tabBarBgVersion)
            .putFloat("tab_bar_bg_dim_alpha", next.tabBarBgDimAlpha.coerceIn(0f, 0.90f))
            .apply()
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
                    title = "Firefox Add-ons (AMO)",
                    url = "https://addons.mozilla.org/en-US/android/"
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
        root.put("app", "Shri Anveshaka Agni")
        root.put("exportedAt", System.currentTimeMillis())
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
        val arr = runCatching {
            val trimmed = raw.trim()
            if (trimmed.startsWith("[")) JSONArray(trimmed)
            else JSONObject(trimmed).getJSONArray("bookmarks")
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
        if (url.isBlank() || url.startsWith("about:") || url.startsWith("http://127.0.0.1")) return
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
