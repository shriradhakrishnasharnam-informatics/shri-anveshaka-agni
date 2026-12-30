/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.updater

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.BuildConfig
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.UpdateReleaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Opt-in, zero-telemetry update checker querying GitHub Releases API directly.
 * Verifies downloaded APKs against SHA256SUMS.txt before prompting Android installer.
 */
object UpdateChecker {

    private const val API_URL =
        "https://api.github.com/repos/Shriradhakrishnasharnam-Informatics/shriradhakrishna-anveshaka-agni/releases/latest"

    suspend fun checkLatestRelease(): Result<UpdateReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "ShriradhakrishnaAnveshakaAgni/${BuildConfig.VERSION_NAME}")
            }
            val body = try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("GitHub Releases API returned HTTP $code")
                }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                runCatching { conn.disconnect() }
            }
            val json = JSONObject(body)
            val tag = json.optString("tag_name")
            val version = tag.removePrefix("v")
            val assets = json.optJSONArray("assets")

            var apkUrl: String? = null
            var apkName: String? = null
            var checksumsUrl: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name")
                    val url = a.optString("browser_download_url")
                    if (name.equals("SHA256SUMS.txt", ignoreCase = true)) {
                        checksumsUrl = url
                    } else if (name.endsWith(".apk") && name.contains("arm64-v8a")) {
                        apkUrl = url
                        apkName = name
                    } else if (apkUrl == null && name.endsWith(".apk")) {
                        apkUrl = url
                        apkName = name
                    }
                }
            }

            UpdateReleaseInfo(
                tagName = tag,
                version = version,
                htmlUrl = json.optString("html_url"),
                apkDownloadUrl = apkUrl,
                apkFileName = apkName,
                checksumsUrl = checksumsUrl,
                releaseNotes = json.optString("body")
            )
        }
    }

    fun isNewerVersion(remote: String, current: String = BuildConfig.GECKOVIEW_VERSION): Boolean {
        val r = remote.split(".").mapNotNull { it.toLongOrNull() }
        val c = current.split(".").mapNotNull { it.toLongOrNull() }
        val max = maxOf(r.size, c.size)
        for (i in 0 until max) {
            val rv = r.getOrElse(i) { 0L }
            val cv = c.getOrElse(i) { 0L }
            if (rv != cv) return rv > cv
        }
        return false
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        release: UpdateReleaseInfo
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val apkUrl = release.apkDownloadUrl ?: error("No APK asset attached to ${release.tagName}")
            val fileName = release.apkFileName ?: "ShriradhakrishnaAnveshakaAgni-${release.version}.apk"
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(updatesDir, fileName)

            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                instanceFollowRedirects = true
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) error("APK download returned HTTP $code")
                conn.inputStream.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            } finally {
                runCatching { conn.disconnect() }
            }

            // Verify SHA-256 checksum when SHA256SUMS.txt is published
            val sumsUrl = release.checksumsUrl
            if (!sumsUrl.isNullOrBlank()) {
                val sumsConn = (URL(sumsUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 12_000
                    instanceFollowRedirects = true
                }
                val sumsText = try {
                    sumsConn.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    runCatching { sumsConn.disconnect() }
                }
                val expectedHash = sumsText.lineSequence()
                    .map { it.trim() }
                    .firstOrNull { it.endsWith(fileName) }
                    ?.split(Regex("\\s+"))
                    ?.firstOrNull()
                    ?.lowercase()
                if (!expectedHash.isNullOrBlank()) {
                    val actualHash = sha256(target)
                    if (actualHash != expectedHash) {
                        target.delete()
                        error("SHA-256 mismatch: expected $expectedHash, got $actualHash")
                    }
                }
            }
            target
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            var n: Int
            while (input.read(buf).also { n = it } != -1) {
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
