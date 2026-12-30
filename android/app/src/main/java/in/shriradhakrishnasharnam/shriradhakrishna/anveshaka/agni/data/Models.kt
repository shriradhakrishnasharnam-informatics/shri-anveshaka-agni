/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data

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

enum class DoHPreset(val id: String, val label: String, val uri: String) {
    QUAD9("quad9", "Quad9", "https://dns.quad9.net/dns-query"),
    CLOUDFLARE("cloudflare", "Cloudflare", "https://cloudflare-dns.com/dns-query"),
    MULLVAD("mullvad", "Mullvad", "https://dns.mullvad.net/dns-query"),
    NEXTDNS("nextdns", "NextDNS", "https://dns.nextdns.io/"),
    CUSTOM("custom", "Custom", "");

    companion object {
        fun fromId(id: String): DoHPreset = entries.firstOrNull { it.id == id } ?: QUAD9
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
    SIDE,
    FULL_SHEET
}

enum class VpnMode(val id: String) {
    OFF("off"),
    FREE_ORBOT_DOH("free_orbot"),
    WIREGUARD_CONF("wireguard"),
    BYO_PROXY("proxy");

    companion object {
        fun fromId(id: String): VpnMode = entries.firstOrNull { it.id == id } ?: OFF
    }
}

enum class VpnProviderPreset(val id: String, val label: String) {
    ORBOT("orbot", "Orbot (Tor)"),
    PROTON("proton", "Proton VPN"),
    EXTERNAL_WG("external", "External VPN"),
    CUSTOM("custom", "Custom");

    companion object {
        fun fromId(id: String): VpnProviderPreset = when (id) {
            "mozilla", "external" -> EXTERNAL_WG
            else -> entries.firstOrNull { it.id == id } ?: ORBOT
        }
    }
}

enum class ToolbarPosition(val id: String) {
    TOP("top"),
    BOTTOM("bottom");

    companion object {
        fun fromId(id: String): ToolbarPosition = entries.firstOrNull { it.id == id } ?: BOTTOM
    }
}

enum class OpenLinksInApps(val id: String) {
    ASK("ask"),
    ALWAYS("always"),
    NEVER("never");

    companion object {
        fun fromId(id: String): OpenLinksInApps = entries.firstOrNull { it.id == id } ?: ASK
    }
}

enum class ProxyProtocol(val id: String, val label: String) {
    SOCKS5("socks", "SOCKS5 (Remote DNS)"),
    SOCKS4("socks4", "SOCKS4"),
    HTTPS("https", "HTTPS"),
    HTTP("http", "HTTP");

    companion object {
        fun fromId(id: String): ProxyProtocol = entries.firstOrNull { it.id == id } ?: SOCKS5
    }
}

enum class SiteVpnRule(val id: String) {
    FOLLOW_GLOBAL("follow_global"),
    ALWAYS_ON("always_on"),
    BYPASS("bypass");

    companion object {
        fun fromId(id: String): SiteVpnRule = entries.firstOrNull { it.id == id } ?: FOLLOW_GLOBAL
    }
}

enum class HomepagePhotoScale(val id: String) {
    FIT("fit"),
    FILL("fill");

    companion object {
        fun fromId(id: String): HomepagePhotoScale = entries.firstOrNull { it.id == id } ?: FIT
    }
}

enum class HomepagePhotoStyle(val id: String) {
    ROUNDED_CARD("rounded"),
    EDGE_TO_EDGE("edge");

    companion object {
        fun fromId(id: String): HomepagePhotoStyle = entries.firstOrNull { it.id == id } ?: ROUNDED_CARD
    }
}

enum class HomepageWallpaperMode(val id: String) {
    SANCTUARY("sanctuary"),
    MINIMAL("minimal"),
    CUSTOM("custom");

    companion object {
        fun fromId(id: String): HomepageWallpaperMode = entries.firstOrNull { it.id == id } ?: SANCTUARY
    }
}

enum class ReaderTheme(val id: String) {
    LIGHT("light"),
    SEPIA("sepia"),
    DARK("dark"),
    GRAYSCALE("grayscale");

    companion object {
        fun fromId(id: String): ReaderTheme = entries.firstOrNull { it.id == id } ?: SEPIA
    }
}

enum class ReaderFont(val id: String) {
    SERIF("serif"),
    SANS("sans"),
    DEVANAGARI("devanagari");

    companion object {
        fun fromId(id: String): ReaderFont = entries.firstOrNull { it.id == id } ?: DEVANAGARI
    }
}

data class ReaderArticle(
    val title: String,
    val byline: String,
    val siteName: String,
    val excerpt: String,
    val readingTimeMinutes: Int,
    val contentHtml: String,
    val textContent: String,
    val sourceUrl: String
)

data class BrowserSettings(
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val customSearchUrl: String = "https://duckduckgo.com/?q=%s",
    val trackingProtection: TrackingProtectionLevel = TrackingProtectionLevel.STRICT,
    val httpsOnly: Boolean = true,
    val dohMode: DoHMode = DoHMode.INCREASED,
    val dohPreset: DoHPreset = DoHPreset.QUAD9,
    val dohUri: String = "https://dns.quad9.net/dns-query",
    val webRtcHardening: Boolean = true,
    val globalDesktopMode: Boolean = false,
    val grayscaleMode: Boolean = false,
    val eInkContrastMode: Boolean = false,
    val forceEnableZoom: Boolean = true,
    val readerModeDefault: Boolean = false,
    val readerTheme: ReaderTheme = ReaderTheme.SEPIA,
    val readerFont: ReaderFont = ReaderFont.DEVANAGARI,
    val readerFontSizeSp: Int = 18,
    val readerLineHeightMultiplier: Float = 1.65f,
    val readerMaxWidthDp: Int = 720,
    val defaultZoomPercent: Int = 100,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val remoteDebuggingEnabled: Boolean = false,
    val deleteOnQuit: Boolean = false,
    val languageTag: String = "en",
    val showQuickLinks: Boolean = true,
    val homepageUrl: String = BrowserTabState.ABOUT_HOME,
    val homepageWallpaperMode: HomepageWallpaperMode = HomepageWallpaperMode.SANCTUARY,
    val tabBarBgImagePath: String? = null,
    val tabBarBgVersion: Long = 0L,
    val tabBarBgDimAlpha: Float = 0.45f,
    val homePhotoPath: String? = null,
    val homePhotoVersion: Long = 0L,
    val homePhotoScale: HomepagePhotoScale = HomepagePhotoScale.FIT,
    val homePhotoStyle: HomepagePhotoStyle = HomepagePhotoStyle.EDGE_TO_EDGE,
    val homePhotoDimAlpha: Float = 0.0f,
    val homePhotoSyncGrayscale: Boolean = true,
    val homePhotoDisabled: Boolean = false,
    // General & Labs preferences
    val autoCloseTabs: String = "never",
    val openOnHomepage: Boolean = true,
    val profileName: String = "Local Offline Vault",
    val toolbarPosition: ToolbarPosition = ToolbarPosition.BOTTOM,
    val tabletTabStripEnabled: Boolean = true,
    val passwordsLocalEnabled: Boolean = true,
    val accessibilityFontScalePercent: Int = 100,
    val notificationsAllowed: Boolean = true,
    val openLinksInApps: OpenLinksInApps = OpenLinksInApps.ASK,
    val downloadAskLocation: Boolean = false,
    val remoteImprovementsEnabled: Boolean = false,
    val deleteOnQuitHistory: Boolean = true,
    val deleteOnQuitCookies: Boolean = true,
    val deleteOnQuitCache: Boolean = true,
    val emailMasksEnabled: Boolean = false,
    val paymentAutofillEnabled: Boolean = false,
    val pageSummariesEnabled: Boolean = false,
    val aiControlsEnabled: Boolean = false,
    val privateScreenshotBlock: Boolean = true,
    // Developer Settings Gate (STRICTLY OFF BY DEFAULT!)
    val developerModeEnabled: Boolean = false,
    val allowInternalUrls: Boolean = false,
    val allowLocalXpiInstall: Boolean = false,
    val devtoolsMenuEnabled: Boolean = false,
    val customPrefsJson: String = "{}",
    val featureFlagsJson: String = "{}",
    // VPN / Privacy Routing (ALWAYS OFF by default on fresh install!)
    val vpnEnabled: Boolean = false,
    val vpnMode: VpnMode = VpnMode.OFF,
    val vpnPreset: VpnProviderPreset = VpnProviderPreset.ORBOT,
    val proxyProtocol: ProxyProtocol = ProxyProtocol.SOCKS5,
    val proxyHost: String = "",
    val proxyPort: Int = 0,
    val proxyUsername: String = "",
    val proxyDns: Boolean = true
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
    val siteSecurity: `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.security.SiteSecurityInfo? = null,
    val isDevToolsTab: Boolean = false,
    val crashed: Boolean = false
) {
    companion object {
        const val ABOUT_HOME = "about:shriradhakrishna-home"
        const val LEGACY_ABOUT_HOME = "about:shri-home"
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
