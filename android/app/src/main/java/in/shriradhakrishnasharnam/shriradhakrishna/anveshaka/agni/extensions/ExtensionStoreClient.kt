/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.extensions

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class StoreExtensionItem(
    val slug: String,
    val guid: String,
    val name: String,
    val summary: String,
    val iconUrl: String,
    val rating: Double,
    val reviewCount: Int,
    val xpiUrl: String,
    val version: String = ""
)

/**
 * Queries the public Android-compatible WebExtension catalog API (no API key required)
 * and keeps an offline-resilient curated fallback list of popular open-source & privacy add-ons.
 */
object ExtensionStoreClient {

    private const val API_BASE = "https://addons.mozilla.org/api/v5/addons/search/"
    private const val STORE_WEB_URL = "https://addons.mozilla.org/en-US/android/extensions/"

    private val iconCache = LruCache<String, Bitmap>(64)

    fun getStoreWebUrl(): String = STORE_WEB_URL

    suspend fun fetchRecommended(limit: Int = 24): List<StoreExtensionItem> =
        withContext(Dispatchers.IO) {
            val url = "$API_BASE?app=android&type=extension&sort=users&page_size=$limit"
            val live = runCatching { fetchFromUrl(url) }.getOrDefault(emptyList())
            if (live.isNotEmpty()) live else FALLBACK_RECOMMENDED
        }

    suspend fun search(query: String, limit: Int = 24): List<StoreExtensionItem> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isBlank()) return@withContext fetchRecommended(limit)
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = "$API_BASE?app=android&type=extension&q=$encoded&page_size=$limit"
            val live = runCatching { fetchFromUrl(url) }.getOrDefault(emptyList())
            if (live.isNotEmpty()) {
                live
            } else {
                FALLBACK_RECOMMENDED.filter {
                    it.name.contains(trimmed, ignoreCase = true) ||
                        it.summary.contains(trimmed, ignoreCase = true)
                }
            }
        }

    suspend fun loadIconBitmap(iconUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        if (iconUrl.isBlank()) return@withContext null
        iconCache.get(iconUrl)?.let { return@withContext it }
        runCatching {
            val conn = (URL(iconUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 8_000
                instanceFollowRedirects = true
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext null
                val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
                iconCache.put(iconUrl, bmp)
                bmp
            } finally {
                runCatching { conn.disconnect() }
            }
        }.getOrNull()
    }

    private fun fetchFromUrl(apiUrl: String): List<StoreExtensionItem> {
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 9_000
            readTimeout = 12_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
        }
        val body = try {
            if (conn.responseCode !in 200..299) return emptyList()
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            runCatching { conn.disconnect() }
        }
        return parseSearchJson(body)
    }

    internal fun parseSearchJson(rawJson: String): List<StoreExtensionItem> {
        if (rawJson.isBlank()) return emptyList()
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("results") ?: return emptyList()
        val out = ArrayList<StoreExtensionItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val slug = obj.optString("slug").takeIf { it.isNotBlank() } ?: continue
            val guid = obj.optString("guid")
            val name = localizedString(obj.optJSONObject("name")).ifBlank { slug }
            val rawSummary = localizedString(obj.optJSONObject("summary"))
            val summary = sanitizeSummary(rawSummary)
            val iconUrl = obj.optString("icon_url")
            val ratings = obj.optJSONObject("ratings")
            val avg = ratings?.optDouble("average", 0.0) ?: 0.0
            val count = ratings?.optInt("count", 0) ?: 0
            val currentVer = obj.optJSONObject("current_version")
            val version = currentVer?.optString("version").orEmpty()
            val xpiUrl = currentVer?.optJSONObject("file")?.optString("url").orEmpty()
            if (xpiUrl.isBlank()) continue
            out.add(
                StoreExtensionItem(
                    slug = slug,
                    guid = guid,
                    name = name,
                    summary = summary,
                    iconUrl = iconUrl,
                    rating = avg,
                    reviewCount = count,
                    xpiUrl = xpiUrl,
                    version = version
                )
            )
        }
        return out
    }

    private fun localizedString(obj: JSONObject?): String {
        if (obj == null) return ""
        val enUs = obj.optString("en-US")
        if (enUs.isNotBlank()) return enUs
        val enGb = obj.optString("en-GB")
        if (enGb.isNotBlank()) return enGb
        val keys = obj.keys()
        while (keys.hasNext()) {
            val v = obj.optString(keys.next())
            if (v.isNotBlank()) return v
        }
        return ""
    }

    private fun sanitizeSummary(raw: String): String =
        raw.replace(Regex("\\s+"), " ").trim()

    val FALLBACK_RECOMMENDED: List<StoreExtensionItem> = listOf(
        StoreExtensionItem(
            slug = "ublock-origin",
            guid = "uBlock0@raymondhill.net",
            name = "uBlock Origin",
            summary = "Finally, an efficient wide-spectrum content blocker. Easy on CPU and memory.",
            iconUrl = "",
            rating = 4.8,
            reviewCount = 22000,
            xpiUrl = ""
        ),
        StoreExtensionItem(
            slug = "darkreader",
            guid = "addon@darkreader.org",
            name = "Dark Reader",
            summary = "Dark mode for every website. Take care of your eyes for night and daily browsing.",
            iconUrl = "",
            rating = 4.7,
            reviewCount = 7200,
            xpiUrl = ""
        ),
        StoreExtensionItem(
            slug = "privacy-badger17",
            guid = "jid1-MnnxcxisBPnSXQ@jetpack",
            name = "Privacy Badger",
            summary = "Automatically learns to block invisible trackers across websites.",
            iconUrl = "",
            rating = 4.6,
            reviewCount = 1900,
            xpiUrl = ""
        ),
        StoreExtensionItem(
            slug = "noscript",
            guid = "{73a6fe31-595d-460b-a920-fcc0f8843232}",
            name = "NoScript",
            summary = "Maximum protection: allows active content only for trusted domains of your choice.",
            iconUrl = "",
            rating = 4.5,
            reviewCount = 2500,
            xpiUrl = ""
        ),
        StoreExtensionItem(
            slug = "adguard-adblocker",
            guid = "adguardadblocker@adguard.com",
            name = "AdGuard AdBlocker",
            summary = "Strong content blocker against advertising, trackers, and pop-ups.",
            iconUrl = "",
            rating = 4.6,
            reviewCount = 7000,
            xpiUrl = ""
        ),
        StoreExtensionItem(
            slug = "leechblock-ng",
            guid = "leechblockng@proginosko.com",
            name = "LeechBlock NG",
            summary = "Simple productivity tool for blocking distracting websites on a schedule.",
            iconUrl = "",
            rating = 4.7,
            reviewCount = 1050,
            xpiUrl = ""
        ),
        StoreExtensionItem(
            slug = "user-agent-string-switcher",
            guid = "{a6c4a591-f1b2-4f03-b3ff-767e5bedf4e7}",
            name = "User-Agent Switcher and Manager",
            summary = "Spoof user-agent strings to control how websites identify your browser.",
            iconUrl = "",
            rating = 4.3,
            reviewCount = 309,
            xpiUrl = ""
        )
    )
}
