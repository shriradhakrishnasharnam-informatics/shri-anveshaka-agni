/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.themes

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Native desktop Firefox static WebExtension theme (.xpi / AMO) engine.
 * Parses manifest.json "theme" colors/images with zip-bomb & OOM safeguards,
 * persists extracted assets under filesDir/themes/, and paints the native
 * Android tab bar, toolbar, address pill, overflow menu, and status bar.
 */
data class AgniFirefoxTheme(
    val id: String,
    val name: String,
    val version: String = "",
    val isDefault: Boolean = false,
    val frame: Int? = null,
    val frameInactive: Int? = null,
    val tabSelected: Int? = null,
    val tabBackgroundText: Int? = null,
    val tabText: Int? = null,
    val tabLine: Int? = null,
    val toolbar: Int? = null,
    val toolbarText: Int? = null,
    val toolbarField: Int? = null,
    val toolbarFieldText: Int? = null,
    val toolbarFieldBorder: Int? = null,
    val toolbarFieldFocus: Int? = null,
    val icons: Int? = null,
    val popup: Int? = null,
    val popupText: Int? = null,
    val accentColor: Int? = null,
    val textColor: Int? = null,
    val themeFrameImagePath: String? = null,
    val additionalBackgroundPaths: List<String> = emptyList(),
    val additionalBackgroundAlignments: List<String> = emptyList(),
    val additionalBackgroundTilings: List<String> = emptyList(),
    val versionStamp: Long = 0L
) {
    /** Best-effort header background color (frame -> accentColor). */
    val effectiveFrameColor: Int? get() = frame ?: accentColor

    /** Best-effort tab bar text color for inactive tabs. */
    val effectiveInactiveTabText: Int? get() = tabBackgroundText ?: textColor ?: tabText

    /** Best-effort tab bar text color for active tab. */
    val effectiveActiveTabText: Int? get() = tabText ?: toolbarText ?: textColor

    /** Best-effort toolbar icon tint. */
    val effectiveIconTint: Int? get() = icons ?: toolbarText ?: textColor

    companion object {
        val DEFAULT = AgniFirefoxTheme(
            id = "default",
            name = "Shriradhakrishna Anveshaka Agni Default",
            isDefault = true
        )
    }
}

sealed class XpiInspectionResult {
    data class Theme(val manifest: JSONObject) : XpiInspectionResult()
    data class Extension(val manifest: JSONObject) : XpiInspectionResult()
    data class Invalid(val reason: String) : XpiInspectionResult()
}

class FirefoxThemeManager(private val context: Context) {

    private val prefs: SharedPreferences = run {
        val next = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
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
    private val themesRoot: File = File(context.filesDir, "themes").apply { mkdirs() }
    private val indexFile: File = File(themesRoot, "themes_index.json")

    private val _installedThemes = MutableStateFlow<List<AgniFirefoxTheme>>(emptyList())
    val installedThemes: StateFlow<List<AgniFirefoxTheme>> = _installedThemes.asStateFlow()

    private val _activeTheme = MutableStateFlow(AgniFirefoxTheme.DEFAULT)
    val activeTheme: StateFlow<AgniFirefoxTheme> = _activeTheme.asStateFlow()

    init {
        safeRestoreState()
    }

    fun safeRestoreState(forceDefault: Boolean = false) {
        runCatching {
            val loaded = loadThemesIndex()
            _installedThemes.value = loaded
            if (forceDefault) {
                _activeTheme.value = AgniFirefoxTheme.DEFAULT
                return
            }
            val activeId = prefs.getString(KEY_ACTIVE_THEME_ID, "default") ?: "default"
            if (activeId == "default") {
                _activeTheme.value = AgniFirefoxTheme.DEFAULT
            } else {
                val matched = loaded.firstOrNull { it.id == activeId }
                if (matched != null && validateThemeAssets(matched)) {
                    _activeTheme.value = matched
                } else {
                    Log.w(TAG, "Saved theme '$activeId' missing/corrupt; falling back to default")
                    prefs.edit().putString(KEY_ACTIVE_THEME_ID, "default").apply()
                    _activeTheme.value = AgniFirefoxTheme.DEFAULT
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Theme restore failed; falling back to default", err)
            _activeTheme.value = AgniFirefoxTheme.DEFAULT
        }
    }

    fun applyTheme(themeId: String) {
        if (themeId == "default") {
            resetToDefault()
            return
        }
        val matched = _installedThemes.value.firstOrNull { it.id == themeId } ?: return
        _activeTheme.value = matched.copy(versionStamp = System.currentTimeMillis())
        prefs.edit().putString(KEY_ACTIVE_THEME_ID, matched.id).apply()
    }

    fun resetToDefault() {
        _activeTheme.value = AgniFirefoxTheme.DEFAULT
        prefs.edit().putString(KEY_ACTIVE_THEME_ID, "default").apply()
    }

    fun deleteTheme(themeId: String) {
        runCatching {
            val next = _installedThemes.value.filterNot { it.id == themeId }
            _installedThemes.value = next
            saveThemesIndex(next)
            val dir = File(themesRoot, sanitizeId(themeId))
            if (dir.exists() && dir.canonicalPath.startsWith(themesRoot.canonicalPath)) {
                dir.deleteRecursively()
            }
            if (_activeTheme.value.id == themeId) {
                resetToDefault()
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed deleting theme $themeId", err)
        }
    }

    suspend fun installThemeFromXpi(xpiFile: File): Result<AgniFirefoxTheme> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!xpiFile.exists() || xpiFile.length() == 0L) {
                    error("Theme file is missing or empty")
                }
                if (xpiFile.length() > MAX_ARCHIVE_BYTES) {
                    error("Theme archive exceeds 25 MB safety limit")
                }

                val entries = readZipEntriesSafe(xpiFile)
                val manifestBytes = entries["manifest.json"]
                    ?: error("manifest.json missing in .xpi")
                val manifest = JSONObject(String(manifestBytes, Charsets.UTF_8))
                val themeObj = manifest.optJSONObject("theme")
                    ?: error("This .xpi does not declare a static Firefox theme")

                val rawId = manifest.optJSONObject("browser_specific_settings")
                    ?.optJSONObject("gecko")
                    ?.optString("id")
                    ?.takeIf { it.isNotBlank() }
                    ?: manifest.optJSONObject("applications")
                        ?.optJSONObject("gecko")
                        ?.optString("id")
                        ?.takeIf { it.isNotBlank() }
                    ?: manifest.optString("name").ifBlank { "theme_${System.currentTimeMillis()}" }

                val themeId = sanitizeId(rawId)
                val themeName = manifest.optString("name").ifBlank { themeId }
                val version = manifest.optString("version").orEmpty()

                val targetDir = File(themesRoot, themeId)
                if (targetDir.exists()) targetDir.deleteRecursively()
                targetDir.mkdirs()

                val colorsObj = themeObj.optJSONObject("colors")
                val imagesObj = themeObj.optJSONObject("images")
                val propsObj = themeObj.optJSONObject("properties")

                // Extract main theme frame image (also supports legacy headerURL)
                val frameEntryName = imagesObj?.optString("theme_frame")?.takeIf { it.isNotBlank() }
                    ?: imagesObj?.optString("headerURL")?.takeIf { it.isNotBlank() }
                val extractedFrame = frameEntryName?.let {
                    extractDecodableImage(it, entries, targetDir, "frame")
                }

                // Extract additional backgrounds
                val addPaths = mutableListOf<String>()
                val addArr = imagesObj?.optJSONArray("additional_backgrounds")
                if (addArr != null) {
                    for (i in 0 until minOf(addArr.length(), 4)) {
                        val entryName = addArr.optString(i).takeIf { it.isNotBlank() } ?: continue
                        val saved = extractDecodableImage(entryName, entries, targetDir, "bg_$i")
                        if (saved != null) addPaths.add(saved)
                    }
                }

                val alignments = readStringList(propsObj?.optJSONArray("additional_backgrounds_alignment"))
                val tilings = readStringList(propsObj?.optJSONArray("additional_backgrounds_tiling"))

                val parsed = AgniFirefoxTheme(
                    id = themeId,
                    name = themeName,
                    version = version,
                    isDefault = false,
                    frame = parseThemeColor(colorsObj, "frame"),
                    frameInactive = parseThemeColor(colorsObj, "frame_inactive"),
                    tabSelected = parseThemeColor(colorsObj, "tab_selected"),
                    tabBackgroundText = parseThemeColor(colorsObj, "tab_background_text"),
                    tabText = parseThemeColor(colorsObj, "tab_text"),
                    tabLine = parseThemeColor(colorsObj, "tab_line"),
                    toolbar = parseThemeColor(colorsObj, "toolbar"),
                    toolbarText = parseThemeColor(colorsObj, "toolbar_text"),
                    toolbarField = parseThemeColor(colorsObj, "toolbar_field"),
                    toolbarFieldText = parseThemeColor(colorsObj, "toolbar_field_text"),
                    toolbarFieldBorder = parseThemeColor(colorsObj, "toolbar_field_border"),
                    toolbarFieldFocus = parseThemeColor(colorsObj, "toolbar_field_focus"),
                    icons = parseThemeColor(colorsObj, "icons"),
                    popup = parseThemeColor(colorsObj, "popup"),
                    popupText = parseThemeColor(colorsObj, "popup_text"),
                    accentColor = parseThemeColor(colorsObj, "accentcolor"),
                    textColor = parseThemeColor(colorsObj, "textcolor"),
                    themeFrameImagePath = extractedFrame,
                    additionalBackgroundPaths = addPaths,
                    additionalBackgroundAlignments = alignments,
                    additionalBackgroundTilings = tilings,
                    versionStamp = System.currentTimeMillis()
                )

                val updatedList = listOf(parsed) + _installedThemes.value.filterNot { it.id == parsed.id }
                _installedThemes.value = updatedList
                saveThemesIndex(updatedList)
                _activeTheme.value = parsed
                prefs.edit().putString(KEY_ACTIVE_THEME_ID, parsed.id).apply()
                parsed
            }
        }

    suspend fun installThemeFromUri(uri: Uri): Result<AgniFirefoxTheme> =
        withContext(Dispatchers.IO) {
            runCatching {
                val temp = File(context.cacheDir, "theme_${System.currentTimeMillis()}.xpi")
                try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(temp).use { output ->
                            copyWithCap(input, output, MAX_ARCHIVE_BYTES)
                        }
                    } ?: error("Cannot open selected .xpi file")
                    installThemeFromXpi(temp).getOrThrow()
                } finally {
                    runCatching { temp.delete() }
                }
            }
        }

    private fun readZipEntriesSafe(file: File): Map<String, ByteArray> {
        val out = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L
        var entryCount = 0
        file.inputStream().buffered().use { raw ->
            ZipInputStream(raw).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_ENTRY_COUNT) {
                        error("Archive exceeds maximum entry count ($MAX_ENTRY_COUNT)")
                    }
                    if (!entry.isDirectory) {
                        val normalized = entry.name.replace('\\', '/').trimStart('/')
                        if (normalized.contains("..")) {
                            zis.closeEntry()
                            continue
                        }
                        // Only buffer manifest.json and candidate image files to stay memory-safe
                        val lower = normalized.lowercase(Locale.US)
                        val interesting = lower == "manifest.json" ||
                            lower.endsWith(".png") || lower.endsWith(".jpg") ||
                            lower.endsWith(".jpeg") || lower.endsWith(".webp") ||
                            lower.endsWith(".gif") || lower.endsWith(".bmp")
                        if (interesting) {
                            val baos = ByteArrayOutputStream()
                            val buf = ByteArray(8192)
                            var entrySize = 0L
                            while (true) {
                                val n = zis.read(buf)
                                if (n == -1) break
                                entrySize += n
                                totalBytes += n
                                if (entrySize > MAX_SINGLE_ENTRY_BYTES) {
                                    error("Theme asset exceeds 10 MB limit: $normalized")
                                }
                                if (totalBytes > MAX_TOTAL_EXTRACTED_BYTES) {
                                    error("Extracted theme exceeds 30 MB limit")
                                }
                                baos.write(buf, 0, n)
                            }
                            out[normalized] = baos.toByteArray()
                        }
                    }
                    zis.closeEntry()
                }
            }
        }
        return out
    }

    private fun extractDecodableImage(
        rawEntryPath: String,
        entries: Map<String, ByteArray>,
        targetDir: File,
        prefix: String
    ): String? {
        val clean = rawEntryPath.replace('\\', '/').trimStart('/').removePrefix("./")
        // Gracefully skip SVGs (Android BitmapFactory cannot decode SVG)
        if (clean.lowercase(Locale.US).endsWith(".svg")) return null

        val bytes = entries[clean]
            ?: entries.entries.firstOrNull { it.key.equals(clean, ignoreCase = true) }?.value
            ?: return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while ((bounds.outWidth / sample) > MAX_IMAGE_WIDTH ||
            (bounds.outHeight / sample) > MAX_IMAGE_HEIGHT
        ) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val isPng = clean.lowercase(Locale.US).endsWith(".png") ||
            clean.lowercase(Locale.US).endsWith(".webp")
        val ext = if (isPng) "png" else "jpg"
        val dest = File(targetDir, "${prefix}.$ext")
        if (!dest.canonicalPath.startsWith(targetDir.canonicalPath)) {
            decoded.recycle()
            return null
        }
        return try {
            FileOutputStream(dest).use { fos ->
                val fmt = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                decoded.compress(fmt, 90, fos)
                fos.flush()
            }
            dest.absolutePath
        } catch (e: Throwable) {
            Log.w(TAG, "Failed saving theme image $clean", e)
            null
        } finally {
            decoded.recycle()
        }
    }

    private fun validateThemeAssets(theme: AgniFirefoxTheme): Boolean {
        val frame = theme.themeFrameImagePath
        if (frame != null && !File(frame).exists()) return false
        return true
    }

    private fun loadThemesIndex(): List<AgniFirefoxTheme> {
        if (!indexFile.exists()) return emptyList()
        val raw = indexFile.readText(Charsets.UTF_8)
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        val result = mutableListOf<AgniFirefoxTheme>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            result.add(themeFromJson(o))
        }
        return result
    }

    private fun saveThemesIndex(list: List<AgniFirefoxTheme>) {
        val arr = JSONArray()
        list.forEach { t -> arr.put(themeToJson(t)) }
        indexFile.writeText(arr.toString(2), Charsets.UTF_8)
    }

    private fun themeToJson(t: AgniFirefoxTheme): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("name", t.name)
        put("version", t.version)
        putOpt("frame", t.frame)
        putOpt("frameInactive", t.frameInactive)
        putOpt("tabSelected", t.tabSelected)
        putOpt("tabBackgroundText", t.tabBackgroundText)
        putOpt("tabText", t.tabText)
        putOpt("tabLine", t.tabLine)
        putOpt("toolbar", t.toolbar)
        putOpt("toolbarText", t.toolbarText)
        putOpt("toolbarField", t.toolbarField)
        putOpt("toolbarFieldText", t.toolbarFieldText)
        putOpt("toolbarFieldBorder", t.toolbarFieldBorder)
        putOpt("toolbarFieldFocus", t.toolbarFieldFocus)
        putOpt("icons", t.icons)
        putOpt("popup", t.popup)
        putOpt("popupText", t.popupText)
        putOpt("accentColor", t.accentColor)
        putOpt("textColor", t.textColor)
        putOpt("themeFrameImagePath", t.themeFrameImagePath)
        put("additionalBackgroundPaths", JSONArray(t.additionalBackgroundPaths))
        put("additionalBackgroundAlignments", JSONArray(t.additionalBackgroundAlignments))
        put("additionalBackgroundTilings", JSONArray(t.additionalBackgroundTilings))
        put("versionStamp", t.versionStamp)
    }

    private fun themeFromJson(o: JSONObject): AgniFirefoxTheme = AgniFirefoxTheme(
        id = o.optString("id", "unknown"),
        name = o.optString("name", "Theme"),
        version = o.optString("version", ""),
        isDefault = false,
        frame = o.optNullableInt("frame"),
        frameInactive = o.optNullableInt("frameInactive"),
        tabSelected = o.optNullableInt("tabSelected"),
        tabBackgroundText = o.optNullableInt("tabBackgroundText"),
        tabText = o.optNullableInt("tabText"),
        tabLine = o.optNullableInt("tabLine"),
        toolbar = o.optNullableInt("toolbar"),
        toolbarText = o.optNullableInt("toolbarText"),
        toolbarField = o.optNullableInt("toolbarField"),
        toolbarFieldText = o.optNullableInt("toolbarFieldText"),
        toolbarFieldBorder = o.optNullableInt("toolbarFieldBorder"),
        toolbarFieldFocus = o.optNullableInt("toolbarFieldFocus"),
        icons = o.optNullableInt("icons"),
        popup = o.optNullableInt("popup"),
        popupText = o.optNullableInt("popupText"),
        accentColor = o.optNullableInt("accentColor"),
        textColor = o.optNullableInt("textColor"),
        themeFrameImagePath = o.optString("themeFrameImagePath").takeIf { it.isNotBlank() },
        additionalBackgroundPaths = readStringList(o.optJSONArray("additionalBackgroundPaths")),
        additionalBackgroundAlignments = readStringList(o.optJSONArray("additionalBackgroundAlignments")),
        additionalBackgroundTilings = readStringList(o.optJSONArray("additionalBackgroundTilings")),
        versionStamp = o.optLong("versionStamp", 0L)
    )

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key) else null

    private fun readStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val v = arr.optString(i).trim()
            if (v.isNotBlank()) out.add(v)
        }
        return out
    }

    private fun parseThemeColor(colors: JSONObject?, key: String): Int? {
        if (colors == null || !colors.has(key) || colors.isNull(key)) return null
        val raw = colors.opt(key) ?: return null
        return when (raw) {
            is JSONArray -> parseColorArray(raw)
            is String -> parseCssColor(raw)
            else -> null
        }
    }

    private fun parseColorArray(arr: JSONArray): Int? {
        if (arr.length() < 3) return null
        val r = arr.optDouble(0, Double.NaN)
        val g = arr.optDouble(1, Double.NaN)
        val b = arr.optDouble(2, Double.NaN)
        if (r.isNaN() || g.isNaN() || b.isNaN()) return null
        val a = if (arr.length() >= 4) {
            val rawA = arr.optDouble(3, 1.0)
            if (rawA <= 1.0) (rawA * 255.0).roundToInt() else rawA.roundToInt()
        } else 255
        return AndroidColor.argb(
            a.coerceIn(0, 255),
            r.roundToInt().coerceIn(0, 255),
            g.roundToInt().coerceIn(0, 255),
            b.roundToInt().coerceIn(0, 255)
        )
    }

    companion object {
        private const val TAG = "FirefoxThemeManager"
        private const val PREFS_NAME = "shriradhakrishna_anveshaka_agni_themes"
        private const val LEGACY_PREFS_NAME = "shri_anveshaka_agni_themes"
        private const val KEY_ACTIVE_THEME_ID = "active_theme_id"
        private const val MAX_ARCHIVE_BYTES = 25L * 1024L * 1024L
        private const val MAX_SINGLE_ENTRY_BYTES = 10L * 1024L * 1024L
        private const val MAX_TOTAL_EXTRACTED_BYTES = 30L * 1024L * 1024L
        private const val MAX_ENTRY_COUNT = 500
        private const val MAX_IMAGE_WIDTH = 1920
        private const val MAX_IMAGE_HEIGHT = 720

        fun inspectXpiType(file: File): XpiInspectionResult {
            return runCatching {
                if (!file.exists() || file.length() == 0L) {
                    return XpiInspectionResult.Invalid("Empty .xpi file")
                }
                if (file.length() > 50L * 1024L * 1024L) {
                    return XpiInspectionResult.Invalid("Archive exceeds 50 MB limit")
                }
                var count = 0
                file.inputStream().buffered().use { raw ->
                    ZipInputStream(raw).use { zis ->
                        while (true) {
                            val entry = zis.nextEntry ?: break
                            count++
                            if (count > MAX_ENTRY_COUNT * 4) {
                                return XpiInspectionResult.Invalid("Too many entries in archive")
                            }
                            val name = entry.name.replace('\\', '/').trimStart('/')
                            if (name.equals("manifest.json", ignoreCase = true)) {
                                val baos = ByteArrayOutputStream()
                                val buf = ByteArray(4096)
                                var total = 0L
                                while (true) {
                                    val n = zis.read(buf)
                                    if (n == -1) break
                                    total += n
                                    if (total > 2 * 1024 * 1024) {
                                        return XpiInspectionResult.Invalid("manifest.json too large")
                                    }
                                    baos.write(buf, 0, n)
                                }
                                val manifest = JSONObject(String(baos.toByteArray(), Charsets.UTF_8))
                                return if (manifest.has("theme") && manifest.optJSONObject("theme") != null) {
                                    XpiInspectionResult.Theme(manifest)
                                } else {
                                    XpiInspectionResult.Extension(manifest)
                                }
                            }
                            zis.closeEntry()
                        }
                    }
                }
                XpiInspectionResult.Invalid("manifest.json not found")
            }.getOrElse { err ->
                XpiInspectionResult.Invalid(err.message ?: "Corrupt .xpi archive")
            }
        }

        fun parseCssColor(rawInput: String): Int? {
            val s = rawInput.trim().lowercase(Locale.US)
            if (s.isBlank() || s == "transparent") return null
            if (s.startsWith("#")) {
                val hex = s.removePrefix("#")
                return runCatching {
                    when (hex.length) {
                        3 -> {
                            val r = hex[0].toString().repeat(2)
                            val g = hex[1].toString().repeat(2)
                            val b = hex[2].toString().repeat(2)
                            AndroidColor.parseColor("#$r$g$b")
                        }
                        4 -> {
                            val r = hex[0].toString().repeat(2)
                            val g = hex[1].toString().repeat(2)
                            val b = hex[2].toString().repeat(2)
                            val a = hex[3].toString().repeat(2)
                            AndroidColor.parseColor("#$a$r$g$b")
                        }
                        6 -> AndroidColor.parseColor("#$hex")
                        8 -> {
                            // CSS #RRGGBBAA -> Android #AARRGGBB
                            val rrggbb = hex.substring(0, 6)
                            val aa = hex.substring(6, 8)
                            AndroidColor.parseColor("#$aa$rrggbb")
                        }
                        else -> null
                    }
                }.getOrNull()
            }
            val rgbMatch = Regex("""rgba?\(\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)(?:\s*,\s*([\d.]+))?\s*\)""")
                .find(s)
            if (rgbMatch != null) {
                val r = rgbMatch.groupValues[1].toFloatOrNull()?.roundToInt() ?: return null
                val g = rgbMatch.groupValues[2].toFloatOrNull()?.roundToInt() ?: return null
                val b = rgbMatch.groupValues[3].toFloatOrNull()?.roundToInt() ?: return null
                val aRaw = rgbMatch.groupValues.getOrNull(4)?.toFloatOrNull() ?: 1f
                val a = if (aRaw <= 1f) (aRaw * 255f).roundToInt() else aRaw.roundToInt()
                return AndroidColor.argb(
                    a.coerceIn(0, 255),
                    r.coerceIn(0, 255),
                    g.coerceIn(0, 255),
                    b.coerceIn(0, 255)
                )
            }
            return runCatching { AndroidColor.parseColor(s) }.getOrNull()
        }

        fun decodeSampledBitmap(path: String, maxWidth: Int = 1920, maxHeight: Int = 720): Bitmap? {
            return runCatching {
                val file = File(path)
                if (!file.exists() || !file.canRead()) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while ((bounds.outWidth / sample) > maxWidth ||
                    (bounds.outHeight / sample) > maxHeight
                ) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }.getOrNull()
        }

        fun isColorLight(colorInt: Int): Boolean {
            val r = AndroidColor.red(colorInt) / 255.0
            val g = AndroidColor.green(colorInt) / 255.0
            val b = AndroidColor.blue(colorInt) / 255.0
            val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
            return lum > 0.55
        }

        fun sanitizeId(raw: String): String =
            raw.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9._-]"), "_")
                .trim('_')
                .take(80)
                .ifBlank { "theme_${System.currentTimeMillis()}" }

        private fun copyWithCap(
            input: java.io.InputStream,
            output: java.io.OutputStream,
            maxBytes: Long
        ) {
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val n = input.read(buf)
                if (n == -1) break
                total += n
                if (total > maxBytes) error("File exceeds ${maxBytes / (1024 * 1024)} MB safety limit")
                output.write(buf, 0, n)
            }
        }

        fun colorHex(colorInt: Int): String =
            String.format(Locale.US, "#%06X", 0xFFFFFF and colorInt)

        fun blendContrastFallback(bgColor: Int): Int =
            if (isColorLight(bgColor)) AndroidColor.parseColor("#1D1512")
            else AndroidColor.parseColor("#FFF8E1")

        @Suppress("unused")
        fun sampleRatio(srcW: Int, srcH: Int, targetW: Int, targetH: Int): Int =
            max(1, max(srcW / max(1, targetW), srcH / max(1, targetH)))
    }
}
