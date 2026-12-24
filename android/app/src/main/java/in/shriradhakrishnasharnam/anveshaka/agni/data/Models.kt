/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni.data

import java.util.UUID

enum class SearchEngine(val id: String, val label: String, val queryUrlTemplate: String) {
    DUCKDUCKGO("ddg", "DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    STARTPAGE("startpage", "Startpage", "https://www.startpage.com/do/search?q=%s"),
    WIKIPEDIA("wikipedia", "Wikipedia", "https://en.wikipedia.org/wiki/Special:Search?search=%s"),
    CUSTOM("custom", "Custom", "https://duckduckgo.com/?q=%s");

    companion object {
        fun fromId(id: String): SearchEngine = entries.firstOrNull { it.id == id } ?: DUCKDUCKGO
    }
}

enum class TrackingProtectionLevel(val id: String) {
    STRICT("strict"),
    STANDARD("standard"),
    OFF("off");

    companion object {
        fun fromId(id: String): TrackingProtectionLevel = entries.firstOrNull { it.id == id } ?: STRICT
    }
}

enum class DoHMode(val id: String, val trrMode: Int) {
    OFF("off", 0),
    INCREASED("increased", 2),
    MAX("max", 3);

    companion object {
        fun fromId(id: String): DoHMode = entries.firstOrNull { it.id == id } ?: INCREASED
    }
}

enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromId(id: String): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class DevToolsDockMode {
    BOTTOM,
    SIDE
}

data class BrowserSettings(
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val customSearchUrl: String = "https://duckduckgo.com/?q=%s",
    val trackingProtection: TrackingProtectionLevel = TrackingProtectionLevel.STRICT,
    val httpsOnly: Boolean = true,
    val dohMode: DoHMode = DoHMode.INCREASED,
    val dohUri: String = "https://dns.quad9.net/dns-query",
    val webRtcHardening: Boolean = true,
    val globalDesktopMode: Boolean = false,
    val grayscaleMode: Boolean = false,
    val readerModeDefault: Boolean = false,
    val defaultZoomPercent: Int = 100,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val remoteDebuggingEnabled: Boolean = false,
    val languageTag: String = "en",
    val tabBarBgImagePath: String? = null,
    val tabBarBgVersion: Long = 0L,
    val tabBarBgDimAlpha: Float = 0.45f
)

data class Bookmark(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class HistoryEntry(
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

data class DownloadItem(
    val id: Long,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val startedAt: Long = System.currentTimeMillis(),
    val status: String = "Started"
)

data class BrowserTabState(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = ABOUT_HOME,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isReaderMode: Boolean = false,
    val isGrayscale: Boolean = false,
    val zoomPercent: Int = 100,
    val isSecure: Boolean = false,
    val isDevToolsTab: Boolean = false,
    val crashed: Boolean = false
) {
    companion object {
        const val ABOUT_HOME = "about:shri-home"
    }
}

enum class ContextMenuKind {
    IMAGE,
    LINK,
    IMAGE_AND_LINK,
    VIDEO,
    AUDIO
}

data class ContextMenuTarget(
    val kind: ContextMenuKind,
    val srcUrl: String? = null,
    val linkUrl: String? = null,
    val title: String? = null,
    val altText: String? = null,
    val pageUrl: String? = null
)

data class InstalledExtensionInfo(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val enabled: Boolean,
    val isBuiltIn: Boolean,
    val permissions: List<String>,
    val origins: List<String>,
    val optionsPageUrl: String?,
    val popupUrl: String?
)

data class PermissionAuditRequest(
    val name: String,
    val id: String,
    val permissions: List<String>,
    val origins: List<String>,
    val onApprove: () -> Unit,
    val onDeny: () -> Unit
)

data class SitePermissionPrompt(
    val uri: String,
    val permissionType: String,
    val onAllow: () -> Unit,
    val onDeny: () -> Unit
)

data class UpdateReleaseInfo(
    val tagName: String,
    val version: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val checksumsUrl: String?,
    val releaseNotes: String
)
