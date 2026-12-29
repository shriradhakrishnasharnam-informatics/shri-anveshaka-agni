/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.crash

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Offline crash recorder & Safe Mode support.
 * Persists full uncaught exception diagnostics synchronously before process exit
 * so users never experience silent force-closes without actionable logs.
 */
object CrashLogger {

    private const val TAG = "AgniCrashLogger"
    private const val CRASH_DIR = "crash_logs"
    private const val LAST_CRASH_FILE = "last_crash.txt"
    private const val NON_FATAL_FILE = "last_nonfatal.log"
    private const val MAX_LOG_BYTES = 256 * 1024

    @Volatile
    var lastScreen: String = "startup"

    @Volatile
    var lastAction: String = "app_onCreate"

    @Volatile
    var lastUrl: String = ""

    @Volatile
    var isSafeModeActive: Boolean = false

    @Volatile
    private var installed = false

    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appCtx = context.applicationContext
            previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    writeCrashLogSync(appCtx, thread, throwable)
                } catch (writeErr: Throwable) {
                    Log.e(TAG, "Failed writing crash log", writeErr)
                } finally {
                    previousHandler?.uncaughtException(thread, throwable)
                }
            }
            installed = true
        }
    }

    private fun crashDir(context: Context): File =
        File(context.filesDir, CRASH_DIR).apply { mkdirs() }

    private fun crashFile(context: Context): File =
        File(crashDir(context), LAST_CRASH_FILE)

    fun hasCrashLog(context: Context): Boolean =
        runCatching {
            val f = crashFile(context)
            f.exists() && f.length() > 0L
        }.getOrDefault(false)

    fun readCrashLog(context: Context): String =
        runCatching {
            val f = crashFile(context)
            if (!f.exists()) return@runCatching ""
            val bytes = f.readBytes()
            val text = if (bytes.size > MAX_LOG_BYTES) {
                String(bytes, 0, MAX_LOG_BYTES, Charsets.UTF_8) + "\n... [truncated]"
            } else {
                String(bytes, Charsets.UTF_8)
            }
            text
        }.getOrDefault("")

    fun clearCrashLog(context: Context) {
        runCatching {
            val f = crashFile(context)
            if (f.exists()) f.delete()
        }
    }

    fun recordNonFatal(context: Context, source: String, error: Throwable?) {
        val msg = error?.message ?: "unknown"
        Log.w(TAG, "[$source] $msg", error)
        runCatching {
            val file = File(crashDir(context), NON_FATAL_FILE)
            val stamp = isoTimestamp()
            val stack = if (error != null) stackTraceToString(error) else "(no exception)"
            val entry = "[$stamp] [$source] $msg\n$stack\n---\n"
            if (file.exists() && file.length() > MAX_LOG_BYTES) {
                file.writeText(entry, Charsets.UTF_8)
            } else {
                file.appendText(entry, Charsets.UTF_8)
            }
        }
    }

    fun saveCrashLogToDownloads(context: Context, content: String): Result<String> = runCatching {
        val safeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "agni-crash-$safeStamp.txt"
        val bytes = content.toByteArray(Charsets.UTF_8)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(
                    MediaStore.Downloads.RELATIVE_PATH,
                    "${Environment.DIRECTORY_DOWNLOADS}/Agni-CrashLogs"
                )
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri: Uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore insert returned null")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: error("Cannot open MediaStore output stream")
                val complete = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, complete, null, null)
            } catch (e: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
            "Downloads/Agni-CrashLogs/$fileName"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "Agni-CrashLogs"
            ).apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { out ->
                out.write(bytes)
                out.flush()
            }
            "Downloads/Agni-CrashLogs/$fileName"
        }
    }

    private fun writeCrashLogSync(context: Context, thread: Thread, throwable: Throwable) {
        val report = buildString {
            appendLine("=== Shriradhakrishna Anveshaka Agni — Crash Report ===")
            appendLine("Timestamp (UTC): ${isoTimestamp()}")
            appendLine("App Version: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
            appendLine("Package ID: ${BuildConfig.APPLICATION_ID}")
            appendLine("GeckoView Version: ${BuildConfig.GECKOVIEW_VERSION}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Supported ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("Thread: ${thread.name} (id=${thread.id})")
            appendLine("Safe Mode Active: $isSafeModeActive")
            appendLine("Last Screen: $lastScreen")
            appendLine("Last Action: $lastAction")
            appendLine("Last URL: ${lastUrl.ifBlank { "(none)" }}")
            appendLine()
            appendLine("--- Stack Trace ---")
            appendLine(stackTraceToString(throwable))
        }
        val target = crashFile(context)
        FileOutputStream(target, false).use { fos ->
            fos.write(report.toByteArray(Charsets.UTF_8))
            fos.flush()
            runCatching { fos.fd.sync() }
        }
    }

    private fun stackTraceToString(throwable: Throwable): String {
        val sw = StringWriter()
        PrintWriter(sw).use { pw ->
            throwable.printStackTrace(pw)
        }
        return sw.toString()
    }

    private fun isoTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
