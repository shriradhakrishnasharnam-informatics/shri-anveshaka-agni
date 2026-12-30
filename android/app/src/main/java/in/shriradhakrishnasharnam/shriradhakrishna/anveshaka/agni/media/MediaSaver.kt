/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.media

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Crash-safe Scoped Storage media downloader.
 * Supports http://, https://, and data: URI payloads (plus blob: via data URI bridge).
 * Writes images to Pictures/Shriradhakrishna Anveshaka Agni/ and other files to Downloads/Shriradhakrishna Anveshaka Agni/.
 */
object MediaSaver {

    const val ALBUM_FOLDER = "Shriradhakrishna Anveshaka Agni"
    private const val MAX_DATA_URI_BYTES = 40 * 1024 * 1024
    private const val MAX_STREAM_BYTES = 250L * 1024L * 1024L

    data class SavedMediaResult(
        val fileName: String,
        val mimeType: String,
        val displayPath: String,
        val uri: Uri?
    )

    suspend fun saveFromUrlOrDataUri(
        context: Context,
        rawUrl: String,
        isImage: Boolean,
        mimeTypeHint: String? = null,
        referer: String? = null,
        userAgent: String? = null,
        cookies: String? = null
    ): Result<SavedMediaResult> = withContext(Dispatchers.IO) {
        runCatching {
            val url = rawUrl.trim()
            if (url.isBlank()) error("Empty URL")

            when {
                url.startsWith("data:", ignoreCase = true) -> {
                    saveDataUri(context, url, isImage, mimeTypeHint)
                }
                url.startsWith("http://", ignoreCase = true) ||
                    url.startsWith("https://", ignoreCase = true) -> {
                    saveHttpStream(
                        context = context,
                        urlString = url,
                        isImage = isImage,
                        mimeTypeHint = mimeTypeHint,
                        referer = referer,
                        userAgent = userAgent,
                        cookies = cookies
                    )
                }
                url.startsWith("blob:", ignoreCase = true) -> {
                    error("BLOB_REQUIRES_JS_EXTRACTION")
                }
                else -> {
                    error("Unsupported URL scheme")
                }
            }
        }
    }

    private fun saveDataUri(
        context: Context,
        dataUri: String,
        isImage: Boolean,
        mimeTypeHint: String?
    ): SavedMediaResult {
        val commaIndex = dataUri.indexOf(',')
        if (commaIndex <= 5) error("Malformed data URI")

        val meta = dataUri.substring(5, commaIndex)
        val payload = dataUri.substring(commaIndex + 1)
        val isBase64 = meta.contains(";base64", ignoreCase = true)
        val declaredMime = meta.substringBefore(';').trim().lowercase(Locale.US)
        val mimeType = when {
            declaredMime.contains("/") -> declaredMime
            !mimeTypeHint.isNullOrBlank() -> mimeTypeHint.substringBefore(';').trim()
            isImage -> "image/png"
            else -> "application/octet-stream"
        }

        val bytes: ByteArray = if (isBase64) {
            if (payload.length > (MAX_DATA_URI_BYTES * 4L / 3L) + 1024L) {
                error("Data URI exceeds 40 MB limit")
            }
            Base64.decode(payload, Base64.DEFAULT)
        } else {
            val decoded = URLDecoder.decode(payload, Charsets.UTF_8.name())
            decoded.toByteArray(Charsets.UTF_8)
        }
        if (bytes.isEmpty()) error("Empty image data")
        if (bytes.size > MAX_DATA_URI_BYTES) error("Image exceeds 40 MB limit")

        val treatAsImage = isImage || mimeType.startsWith("image/")
        val ext = extensionForMime(mimeType, fallback = if (treatAsImage) "png" else "bin")
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = sanitizeFileName(
            (if (treatAsImage) "Agni_IMG_$stamp.$ext" else "Agni_FILE_$stamp.$ext"),
            ext
        )

        return writeBytesToMediaStore(context, fileName, mimeType, treatAsImage, bytes)
    }

    private fun saveHttpStream(
        context: Context,
        urlString: String,
        isImage: Boolean,
        mimeTypeHint: String?,
        referer: String?,
        userAgent: String?,
        cookies: String?
    ): SavedMediaResult {
        val parsed = URL(urlString)
        val conn = (parsed.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty(
                "User-Agent",
                userAgent?.takeIf { it.isNotBlank() }
                    ?: "Mozilla/5.0 (Android; Mobile; GeckoView) ShriradhakrishnaAnveshakaAgni"
            )
            if (!referer.isNullOrBlank() &&
                (referer.startsWith("http://") || referer.startsWith("https://"))
            ) {
                setRequestProperty("Referer", referer)
            }
            if (!cookies.isNullOrBlank()) {
                setRequestProperty("Cookie", cookies)
            }
        }

        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code")
            }
            val contentLength = conn.contentLengthLong
            if (contentLength > MAX_STREAM_BYTES) {
                error("File exceeds 250 MB safety limit")
            }

            val headerMime = conn.contentType?.substringBefore(';')?.trim()?.lowercase(Locale.US)
            val contentDisp = conn.getHeaderField("Content-Disposition")
            val resolvedMime = when {
                !headerMime.isNullOrBlank() && headerMime != "application/octet-stream" -> headerMime
                !mimeTypeHint.isNullOrBlank() -> mimeTypeHint.substringBefore(';').trim().lowercase(Locale.US)
                else -> guessMimeFromUrl(urlString) ?: if (isImage) "image/jpeg" else "application/octet-stream"
            }
            val treatAsImage = isImage || resolvedMime.startsWith("image/")
            val ext = extensionForMime(
                resolvedMime,
                fallback = extensionFromUrl(urlString) ?: if (treatAsImage) "jpg" else "bin"
            )

            val guessed = runCatching {
                URLUtil.guessFileName(urlString, contentDisp, resolvedMime)
            }.getOrNull().orEmpty()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val rawName = if (guessed.isBlank() || guessed == "downloadfile.bin") {
                if (treatAsImage) "Agni_IMG_$stamp.$ext" else "Agni_FILE_$stamp.$ext"
            } else {
                guessed
            }
            val fileName = sanitizeFileName(rawName, ext)

            return conn.inputStream.use { input ->
                streamToMediaStore(context, fileName, resolvedMime, treatAsImage, input)
            }
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    private fun writeBytesToMediaStore(
        context: Context,
        fileName: String,
        mimeType: String,
        isImage: Boolean,
        bytes: ByteArray
    ): SavedMediaResult = streamToMediaStore(
        context = context,
        fileName = fileName,
        mimeType = mimeType,
        isImage = isImage,
        input = bytes.inputStream()
    )

    private fun streamToMediaStore(
        context: Context,
        fileName: String,
        mimeType: String,
        isImage: Boolean,
        input: java.io.InputStream
    ): SavedMediaResult {
        val baseDir = if (isImage) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_DOWNLOADS
        val relPath = "$baseDir/$ALBUM_FOLDER"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = if (isImage) {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(collection, values)
                ?: error("Failed to create MediaStore entry")
            try {
                resolver.openOutputStream(uri)?.use { output ->
                    copyWithLimit(input, output, MAX_STREAM_BYTES)
                    output.flush()
                } ?: error("Failed to open destination stream")
                resolver.update(
                    uri,
                    ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                    null,
                    null
                )
            } catch (e: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
            return SavedMediaResult(
                fileName = fileName,
                mimeType = mimeType,
                displayPath = "$relPath/$fileName",
                uri = uri
            )
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(baseDir),
                ALBUM_FOLDER
            ).apply { mkdirs() }
            val outFile = uniqueFile(dir, fileName)
            FileOutputStream(outFile).use { output ->
                copyWithLimit(input, output, MAX_STREAM_BYTES)
                output.flush()
            }
            return SavedMediaResult(
                fileName = outFile.name,
                mimeType = mimeType,
                displayPath = "$relPath/${outFile.name}",
                uri = Uri.fromFile(outFile)
            )
        }
    }

    private fun copyWithLimit(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        maxBytes: Long
    ) {
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) error("File exceeds maximum allowed size")
            output.write(buffer, 0, read)
        }
        if (total == 0L) error("Downloaded file was empty")
    }

    fun sanitizeFileName(rawName: String, fallbackExt: String): String {
        val base = rawName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .replace("..", "_")
            .trim()
            .trimStart('.')
            .take(120)
        val cleanExt = fallbackExt.trimStart('.').ifBlank { "bin" }.take(10)
        if (base.isBlank()) {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            return "Agni_$stamp.$cleanExt"
        }
        return if (base.contains('.')) base else "$base.$cleanExt"
    }

    fun extensionForMime(mimeType: String, fallback: String): String {
        return when (mimeType.lowercase(Locale.US)) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/avif" -> "avif"
            "image/svg+xml" -> "svg"
            "image/bmp" -> "bmp"
            "video/mp4" -> "mp4"
            "video/webm" -> "webm"
            "audio/mpeg" -> "mp3"
            "audio/ogg" -> "ogg"
            "audio/webm" -> "weba"
            "application/pdf" -> "pdf"
            else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: fallback
        }
    }

    private fun extensionFromUrl(url: String): String? {
        val path = url.substringBefore('?').substringBefore('#')
        val ext = path.substringAfterLast('.', "")
        return ext.takeIf { it.length in 2..5 && it.all { ch -> ch.isLetterOrDigit() } }
            ?.lowercase(Locale.US)
    }

    private fun guessMimeFromUrl(url: String): String? {
        val ext = extensionFromUrl(url) ?: return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
    }

    private fun uniqueFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (candidate.exists() && i < 1000) {
            candidate = File(dir, "${stem}_$i$ext")
            i++
        }
        return candidate
    }
}
