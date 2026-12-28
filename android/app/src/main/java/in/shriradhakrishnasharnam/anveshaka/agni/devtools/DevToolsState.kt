/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni.devtools

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class ConsoleEntry(
    val id: Long = nextId++,
    val level: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    companion object {
        @Volatile
        private var nextId = 1L
    }
}

data class DomNodeSnapshot(
    val nodeId: Int,
    val nodeType: Int,
    val tag: String,
    val idAttr: String = "",
    val classAttr: String = "",
    val text: String = "",
    val attrs: List<Pair<String, String>> = emptyList(),
    val childCount: Int = 0,
    val children: List<DomNodeSnapshot> = emptyList()
)

data class DomStyleInfo(
    val nodeId: Int,
    val tag: String,
    val selector: String,
    val xpath: String,
    val outerHtml: String,
    val textContent: String,
    val inlineCss: String,
    val matched: List<Pair<String, String>>,
    val skippedCrossOrigin: Int,
    val computed: List<Pair<String, String>>
)

data class NetworkEntry(
    val requestId: String,
    val method: String,
    val url: String,
    val host: String,
    val path: String,
    val type: String,
    val status: Int,
    val mimeType: String,
    val size: Long,
    val durationMs: Long,
    val error: String = "",
    val startedAt: Long = 0L,
    val hasBody: Boolean = false
)

data class NetworkDetail(
    val requestId: String,
    val method: String,
    val url: String,
    val status: Int,
    val mimeType: String,
    val size: Long,
    val durationMs: Long,
    val requestHeaders: Map<String, String>,
    val responseHeaders: Map<String, String>,
    val requestPayload: String,
    val responseBody: String,
    val error: String
)

data class SourceAsset(
    val kind: String,
    val title: String,
    val url: String,
    val origin: String,
    val inline: Boolean
)

data class StorageSnapshot(
    val url: String = "",
    val localStorage: List<Pair<String, String>> = emptyList(),
    val sessionStorage: List<Pair<String, String>> = emptyList(),
    val cookies: List> = emptyList(),
    val indexedDb: List<String> = emptyList(),
    val caches: List<String> = emptyList()
)

data class SelfTestResult(
    val bgOk: Boolean,
    val contentOk: Boolean,
    val evalOk: Boolean,
    val evalVal: String,
    val networkCount: Int,
    val domCount: Int,
    val hasProxyApi: Boolean
)

class DevToolsState {

    private val _consoleEntries = MutableStateFlow<List<ConsoleEntry>>(emptyList())
    val consoleEntries: StateFlow<List<ConsoleEntry>> = _consoleEntries.asStateFlow()

    private val _commandHistory = MutableStateFlow<List<String>>(emptyList())
    val commandHistory: StateFlow<List<String>> = _commandHistory.asStateFlow()

    private val _domRoot = MutableStateFlow<DomNodeSnapshot?>(null)
    val domRoot: StateFlow<DomNodeSnapshot?> = _domRoot.asStateFlow()

    private val _selectedStyle = MutableStateFlow<DomStyleInfo?>(null)
    val selectedStyle: StateFlow<DomStyleInfo?> = _selectedStyle.asStateFlow()

    private val _pickerActive = MutableStateFlow(false)
    val pickerActive: StateFlow<Boolean> = _pickerActive.asStateFlow()

    private val _networkEntries = MutableStateFlow<List<NetworkEntry>>(emptyList())
    val networkEntries: StateFlow<List<NetworkEntry>> = _networkEntries.asStateFlow()

    private val _networkDetail = MutableStateFlow<NetworkDetail?>(null)
    val networkDetail: StateFlow<NetworkDetail?> = _networkDetail.asStateFlow()

    private val _preserveLog = MutableStateFlow(false)
    val preserveLog: StateFlow<Boolean> = _preserveLog.asStateFlow()

    private val _disableCache = MutableStateFlow(false)
    val disableCache: StateFlow<Boolean> = _disableCache.asStateFlow()

    private val _sources = MutableStateFlow<List<SourceAsset>>(emptyList())
    val sources: StateFlow<List<SourceAsset>> = _sources.asStateFlow()

    private val _activeSourceContent = MutableStateFlow<Pair<SourceAsset, String>?>(null)
    val activeSourceContent: StateFlow<Pair<SourceAsset, String>?> = _activeSourceContent.asStateFlow()

    private val _storage = MutableStateFlow(StorageSnapshot())
    val storage: StateFlow<StorageSnapshot> = _storage.asStateFlow()

    private val _selfTest = MutableStateFlow<SelfTestResult?>(null)
    val selfTest: StateFlow<SelfTestResult?> = _selfTest.asStateFlow()

    private val _bridgeConnected = MutableStateFlow(false)
    val bridgeConnected: StateFlow<Boolean> = _bridgeConnected.asStateFlow()

    fun setBridgeConnected(connected: Boolean) {
        _bridgeConnected.value = connected
    }

    fun addConsoleEntry(level: String, text: String, timestamp: Long = System.currentTimeMillis()) {
        if (level == "clear") {
            _consoleEntries.value = emptyList()
            return
        }
        val next = (_consoleEntries.value + ConsoleEntry(level = level, text = text, timestamp = timestamp)).takeLast(400)
        _consoleEntries.value = next
    }

    fun recordCommandHistory(expr: String) {
        val t = expr.trim()
        if (t.isBlank()) return
        val next = (_commandHistory.value.filterNot { it == t } + t).takeLast(50)
        _commandHistory.value = next
    }

    fun clearConsole() {
        _consoleEntries.value = emptyList()
    }

    fun loadConsoleHistory(arr: JSONArray?) {
        if (arr == null) return
        val list = mutableListOf<ConsoleEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                ConsoleEntry(
                    level = o.optString("level", "log"),
                    text = o.optString("text"),
                    timestamp = o.optLong("timestamp", System.currentTimeMillis())
                )
            )
        }
        if (list.isNotEmpty()) {
            _consoleEntries.value = list.takeLast(400)
        }
    }

    fun setDomRoot(obj: JSONObject?) {
        _domRoot.value = obj?.let { parseDomNode(it) }
    }

    fun mergeDomChildren(parentId: Int, arr: JSONArray?) {
        if (arr == null) return
        val kids = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseDomNode) }
        val root = _domRoot.value ?: return
        _domRoot.value = replaceChildren(root, parentId, kids)
    }

    private fun replaceChildren(node: DomNodeSnapshot, targetId: Int, kids: List<DomNodeSnapshot>): DomNodeSnapshot {
        if (node.nodeId == targetId) return node.copy(children = kids, childCount = kids.size)
        if (node.children.isEmpty()) return node
        return node.copy(children = node.children.map { replaceChildren(it, targetId, kids) })
    }

    private fun parseDomNode(o: JSONObject): DomNodeSnapshot {
        val attrsArr = o.optJSONArray("attrs")
        val attrs = mutableListOf<Pair<String, String>>()
        if (attrsArr != null) {
            for (i in 0 until attrsArr.length()) {
                val a = attrsArr.optJSONObject(i) ?: continue
                attrs.add(a.optString("name") to a.optString("value"))
            }
        }
        val kidsArr = o.optJSONArray("children")
        val kids = mutableListOf<DomNodeSnapshot>()
        if (kidsArr != null) {
            for (i in 0 until kidsArr.length()) {
                kidsArr.optJSONObject(i)?.let { kids.add(parseDomNode(it)) }
            }
        }
        return DomNodeSnapshot(
            nodeId = o.optInt("nodeId"),
            nodeType = o.optInt("nodeType", 1),
            tag = o.optString("tag"),
            idAttr = o.optString("idAttr"),
            classAttr = o.optString("classAttr"),
            text = o.optString("text"),
            attrs = attrs,
            childCount = o.optInt("childCount", kids.size),
            children = kids
        )
    }

    fun setStyleInfo(o: JSONObject) {
        if (!o.optBoolean("ok", false)) return
        val matched = mutableListOf<Pair<String, String>>()
        o.optJSONArray("matched")?.let { arr ->
            for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                matched.add(r.optString("selector") to r.optString("cssText"))
            }
        }
        val computed = mutableListOf<Pair<String, String>>()
        o.optJSONArray("computed")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                computed.add(c.optString("name") to c.optString("value"))
            }
        }
        _selectedStyle.value = DomStyleInfo(
            nodeId = o.optInt("nodeId"),
            tag = o.optString("tag"),
            selector = o.optString("selector"),
            xpath = o.optString("xpath"),
            outerHtml = o.optString("outerHTML"),
            textContent = o.optString("textContent"),
            inlineCss = o.optString("inlineCss"),
            matched = matched,
            skippedCrossOrigin = o.optInt("skippedCrossOrigin", 0),
            computed = computed
        )
    }

    fun setPickerActive(active: Boolean) {
        _pickerActive.value = active
    }

    fun upsertNetworkEvent(o: JSONObject) {
        val entry = parseNetworkEntry(o) ?: return
        val list = _networkEntries.value.toMutableList()
        val idx = list.indexOfFirst { it.requestId == entry.requestId }
        if (idx >= 0) list[idx] = entry else list.add(entry)
        _networkEntries.value = list.takeLast(300)
    }

    fun setNetworkList(arr: JSONArray?) {
        if (arr == null) return
        val list = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseNetworkEntry) }
        _networkEntries.value = list.takeLast(300)
    }

    fun clearNetwork() {
        _networkEntries.value = emptyList()
        _networkDetail.value = null
    }

    fun setPreserveLog(v: Boolean) {
        _preserveLog.value = v
    }

    fun setDisableCache(v: Boolean) {
        _disableCache.value = v
    }

    private fun parseNetworkEntry(o: JSONObject): NetworkEntry? {
        val id = o.optString("requestId")
        if (id.isBlank()) return null
        return NetworkEntry(
            requestId = id,
            method = o.optString("method", "GET"),
            url = o.optString("url"),
            host = o.optString("host"),
            path = o.optString("path"),
            type = o.optString("type", "other"),
            status = o.optInt("status", 0),
            mimeType = o.optString("mimeType"),
            size = o.optLong("size", 0L),
            durationMs = o.optLong("durationMs", 0L),
            error = o.optString("error"),
            startedAt = o.optLong("startedAt", 0L),
            hasBody = o.optBoolean("hasBody", false)
        )
    }

    fun setNetworkDetail(o: JSONObject) {
        if (!o.optBoolean("ok", false)) return
        _networkDetail.value = NetworkDetail(
            requestId = o.optString("requestId"),
            method = o.optString("method"),
            url = o.optString("url"),
            status = o.optInt("status"),
            mimeType = o.optString("mimeType"),
            size = o.optLong("size"),
            durationMs = o.optLong("durationMs"),
            requestHeaders = jsonObjectToMap(o.optJSONObject("requestHeaders")),
            responseHeaders = jsonObjectToMap(o.optJSONObject("responseHeaders")),
            requestPayload = o.optString("requestPayload"),
            responseBody = o.optString("responseBody"),
            error = o.optString("error")
        )
    }

    fun dismissNetworkDetail() {
        _networkDetail.value = null
    }

    private fun jsonObjectToMap(o: JSONObject?): Map<String, String> {
        if (o == null) return emptyMap()
        val out = linkedMapOf<String, String>()
        o.keys().forEach { k -> out[k] = o.optString(k) }
        return out
    }

    fun setSources(arr: JSONArray?) {
        if (arr == null) return
        val list = mutableListOf<SourceAsset>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                SourceAsset(
                    kind = o.optString("kind", "other"),
                    title = o.optString("title"),
                    url = o.optString("url"),
                    origin = o.optString("origin"),
                    inline = o.optBoolean("inline", false)
                )
            )
        }
        _sources.value = list
    }

    fun setActiveSource(asset: SourceAsset, content: String) {
        _activeSourceContent.value = asset to content
    }

    fun clearActiveSource() {
        _activeSourceContent.value = null
    }

    fun updateStorage(o: JSONObject) {
        if (!o.optBoolean("ok", false)) return
        val readPairs: (String) -> List<Pair<String, String>> = { key ->
            val out = mutableListOf<Pair<String, String>>()
            o.optJSONArray(key)?.let { arr ->
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    out.add(item.optString("key") to item.optString("value"))
                }
            }
            out
        }
        val readStrings: (String) -> List<String> = { key ->
            val out = mutableListOf<String>()
            o.optJSONArray(key)?.let { arr ->
                for (i in 0 until arr.length()) out.add(arr.optString(i))
            }
            out
        }
        _storage.value = _storage.value.copy(
            url = o.optString("url"),
            localStorage = readPairs("localStorage"),
            sessionStorage = readPairs("sessionStorage"),
            indexedDb = readStrings("indexedDB"),
            caches = readStrings("caches")
        )
    }

    fun updateCookies(arr: JSONArray?) {
        val list = mutableListOf>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                list.add(
                    mapOf(
                        "name" to c.optString("name"),
                        "value" to c.optString("value"),
                        "domain" to c.optString("domain"),
                        "path" to c.optString("path", "/")
                    )
                )
            }
        }
        _storage.value = _storage.value.copy(cookies = list)
    }

    fun setSelfTestResult(o: JSONObject) {
        _selfTest.value = SelfTestResult(
            bgOk = o.optBoolean("bgOk", false),
            contentOk = o.optBoolean("contentOk", false),
            evalOk = o.optBoolean("evalOk", false),
            evalVal = o.optString("evalVal"),
            networkCount = o.optInt("networkCount", 0),
            domCount = o.optInt("domCount", 0),
            hasProxyApi = o.optBoolean("hasProxyApi", false)
        )
    }
}

/**
 * Zero-dependency in-process HTTP + RFC 6455 WebSocket server on 127.0.0.1.
 * Serves chii_app.html (chobitsu-compatible Chrome DevTools Frontend) with:
 * - Storage.length shim for Chromium 135+ / Android 16 WebView (fixes chii#107 blank screen)
 * - Automatic en-US.json locale fallback for non-US tablet locales
 * - /cdp WebSocket bridge to GeckoView's shri-devtools-agent
 */
class ShriDevToolsLocalServer(
    private val context: Context,
    private val assetRoot: String = "devtools",
    private val onCdpFromFrontend: (String) -> Unit
) {
    private val executor: ExecutorService = Executors.newCachedThreadPool()
    private val clients = CopyOnWriteArrayList<WsClient>()
    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var running = false

    val port: Int
        get() = serverSocket?.localPort ?: -1

    fun start(): Int {
        if (running && port > 0) return port
        val socket = ServerSocket(0, 128, InetAddress.getByName("127.0.0.1"))
        serverSocket = socket
        running = true
        executor.execute {
            while (running) {
                try {
                    val client = socket.accept()
                    executor.execute { handleConnection(client) }
                } catch (_: Exception) {
                    if (!running) break
                }
            }
        }
        return socket.localPort
    }

    fun stop() {
        running = false
        clients.forEach { it.close() }
        clients.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    fun buildFrontendUrl(): String {
        val p = start()
        val entry = detectEntryAsset()
        return "http://127.0.0.1:$p/$entry?ws=127.0.0.1:$p/cdp"
    }

    fun sendCdpToFrontend(jsonPayload: String) {
        val dead = mutableListOf<WsClient>()
        for (c in clients) {
            if (!c.sendText(jsonPayload)) dead += c
        }
        if (dead.isNotEmpty()) clients.removeAll(dead.toSet())
    }

    private fun detectEntryAsset(): String {
        // chii_app.html MUST be checked first: it is tailored for chobitsu CDP.
        val candidates = listOf(
            "front_end/chii_app.html",
            "front_end/devtools_app.html",
            "front_end/inspector.html",
            "chii_app.html",
            "devtools_app.html",
            "inspector.html",
            "index.html"
        )
        for (rel in candidates) {
            val exists = runCatching {
                context.assets.open("$assetRoot/$rel").use { true }
            }.getOrDefault(false)
            if (exists) return rel
        }
        return "front_end/chii_app.html"
    }

    private fun handleConnection(socket: Socket) {
        try {
            socket.tcpNoDelay = true
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()

            val requestLine = readHttpLine(input) ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val rawPath = runCatching {
                URLDecoder.decode(parts[1].substringBefore("?"), "UTF-8")
            }.getOrDefault(parts[1].substringBefore("?"))

            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = readHttpLine(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    headers[line.substring(0, colon).trim().lowercase()] =
                        line.substring(colon + 1).trim()
                }
            }

            if (headers["upgrade"]?.equals("websocket", ignoreCase = true) == true) {
                handleWebSocket(socket, input, output, headers["sec-websocket-key"].orEmpty())
            } else {
                serveAsset(rawPath, output, headOnly = (method == "HEAD"))
                socket.close()
            }
        } catch (_: Exception) {
            runCatching { socket.close() }
        }
    }

    private fun serveAsset(rawPath: String, output: OutputStream, headOnly: Boolean) {
        val clean = rawPath.removePrefix("/").ifEmpty { detectEntryAsset() }
        if (clean.contains("..")) {
            writeHttpError(output, 403, "Forbidden")
            return
        }

        if (clean == "__agni_shim.js") {
            val bytes = AGNI_SHIM_JS.toByteArray(StandardCharsets.UTF_8)
            writeHttpOk(output, "application/javascript; charset=utf-8", bytes, headOnly)
            return
        }

        val assetPath = "$assetRoot/$clean"
        var bytes = runCatching {
            context.assets.open(assetPath).use { it.readBytes() }
        }.getOrNull()

        // Fallback any trimmed non-US locale JSON to en-US.json so DevTools never crashes on Indian/UK/Hindi locales.
        if (bytes == null && clean.contains("/locales/") && clean.endsWith(".json")) {
            bytes = runCatching {
                context.assets.open("$assetRoot/front_end/core/i18n/locales/en-US.json").use { it.readBytes() }
            }.getOrNull()
        }

        if (bytes == null) {
            writeHttpError(output, 404, "Not Found: $assetPath")
            return
        }

        val mime = guessMime(clean)
        if (clean.endsWith(".html", ignoreCase = true) || clean.endsWith(".htm", ignoreCase = true)) {
            val html = String(bytes, StandardCharsets.UTF_8)
            val shimTag = """<script src="/__agni_shim.js"></script>"""
            val patched = when {
                html.contains("<head>", ignoreCase = true) ->
                    html.replaceFirst(Regex("<head>", RegexOption.IGNORE_CASE), "<head>$shimTag")
                html.contains("<head ", ignoreCase = true) ->
                    html.replaceFirst(Regex("<head[^>]*>", RegexOption.IGNORE_CASE)) { "${it.value}$shimTag" }
                else -> "$shimTag$html"
            }
            bytes = patched.toByteArray(StandardCharsets.UTF_8)
        }

        writeHttpOk(output, mime, bytes, headOnly)
    }

    private fun writeHttpOk(output: OutputStream, mime: String, bytes: ByteArray, headOnly: Boolean) {
        val header = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: $mime\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Cache-Control: no-cache\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(header.toByteArray(StandardCharsets.US_ASCII))
        if (!headOnly) output.write(bytes)
        output.flush()
    }

    private fun handleWebSocket(
        socket: Socket,
        input: BufferedInputStream,
        output: OutputStream,
        secKey: String
    ) {
        val accept = Base64.encodeToString(
            MessageDigest.getInstance("SHA-1")
                .digest("${secKey}258EAFA5-E914-47DA-95CA-C5AB0DC85B11".toByteArray(StandardCharsets.US_ASCII)),
            Base64.NO_WRAP
        )
        val handshake = buildString {
            append("HTTP/1.1 101 Switching Protocols\r\n")
            append("Upgrade: websocket\r\n")
            append("Connection: Upgrade\r\n")
            append("Sec-WebSocket-Accept: $accept\r\n\r\n")
        }
        output.write(handshake.toByteArray(StandardCharsets.US_ASCII))
        output.flush()

        val wsClient = WsClient(socket, output)
        clients.add(wsClient)

        val dis = DataInputStream(input)
        val fragmented = ByteArrayOutputStream()
        try {
            while (running && !socket.isClosed) {
                val b0 = dis.readUnsignedByte()
                val b1 = dis.readUnsignedByte()
                val fin = (b0 and 0x80) != 0
                val opcode = b0 and 0x0F
                val masked = (b1 and 0x80) != 0
                var len = (b1 and 0x7F).toLong()
                when (len) {
                    126L -> len = dis.readUnsignedShort().toLong()
                    127L -> len = dis.readLong()
                }
                if (len < 0 || len > 32L * 1024L * 1024L) break
                val maskKey = if (masked) ByteArray(4).also { dis.readFully(it) } else null
                val payload = ByteArray(len.toInt())
                dis.readFully(payload)
                if (maskKey != null) {
                    for (i in payload.indices) {
                        payload[i] = (payload[i].toInt() xor maskKey[i % 4].toInt()).toByte()
                    }
                }
                when (opcode) {
                    0x8 -> break
                    0x9 -> wsClient.sendRawFrame(0x8A, payload)
                    0x1, 0x0 -> {
                        fragmented.write(payload)
                        if (fin) {
                            val msg = fragmented.toString(StandardCharsets.UTF_8.name())
                            fragmented.reset()
                            onCdpFromFrontend(msg)
                        }
                    }
                }
            }
        } catch (_: EOFException) {
            // Normal close
        } finally {
            clients.remove(wsClient)
            wsClient.close()
        }
    }

    private class WsClient(
        private val socket: Socket,
        private val output: OutputStream
    ) {
        @Synchronized
        fun sendText(text: String): Boolean {
            return sendRawFrame(0x81, text.toByteArray(StandardCharsets.UTF_8))
        }

        @Synchronized
        fun sendRawFrame(firstByte: Int, payload: ByteArray): Boolean {
            return try {
                val len = payload.size
                output.write(firstByte)
                when {
                    len < 126 -> output.write(len)
                    len <= 65535 -> {
                        output.write(126)
                        output.write((len shr 8) and 0xFF)
                        output.write(len and 0xFF)
                    }
                    else -> {
                        output.write(127)
                        val l = len.toLong()
                        for (shift in 56 downTo 0 step 8) {
                            output.write(((l ushr shift) and 0xFF).toInt())
                        }
                    }
                }
                output.write(payload)
                output.flush()
                true
            } catch (_: Exception) {
                false
            }
        }

        fun close() {
            runCatching { socket.close() }
        }
    }

    private fun readHttpLine(input: BufferedInputStream): String? {
        val baos = ByteArrayOutputStream()
        while (true) {
            val ch = input.read()
            if (ch == -1) return if (baos.size() == 0) null else baos.toString("ISO-8859-1")
            if (ch == '\n'.code) break
            if (ch != '\r'.code) baos.write(ch)
        }
        return baos.toString("ISO-8859-1")
    }

    private fun writeHttpError(output: OutputStream, code: Int, message: String) {
        val body = message.toByteArray(StandardCharsets.UTF_8)
        val hdr = "HTTP/1.1 $code $message\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
        output.write(hdr.toByteArray(StandardCharsets.US_ASCII))
        output.write(body)
        output.flush()
    }

    private fun guessMime(path: String): String = when (path.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html; charset=utf-8"
        "js", "mjs" -> "application/javascript; charset=utf-8"
        "css" -> "text/css; charset=utf-8"
        "json", "map" -> "application/json; charset=utf-8"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "avif" -> "image/avif"
        "gif" -> "image/gif"
        "woff2" -> "font/woff2"
        "woff" -> "font/woff"
        "wasm" -> "application/wasm"
        else -> "application/octet-stream"
    }

    companion object {
        // Fixes chii#107 ("Cannot set property length of #<Storage> which has only a getter")
        // on Chromium 135+ / Android 16 System WebView while persisting real preferences.
        private const val AGNI_SHIM_JS = """
(function () {
  "use strict";
  try {
    var orig = null;
    try { orig = window.localStorage; } catch (_) {}
    var mem = Object.create(null);
    if (orig) {
      try {
        for (var i = 0; i < orig.length; i++) {
          var k = orig.key(i);
          if (k != null && k !== "length") mem[k] = orig.getItem(k);
        }
      } catch (_) {}
    }
    var safeStorage = new Proxy(mem, {
      get: function (target, prop) {
        if (prop === "length") return Object.keys(target).length;
        if (prop === "key") return function (idx) { return Object.keys(target)[idx] || null; };
        if (prop === "getItem") return function (key) {
          var s = String(key);
          return Object.prototype.hasOwnProperty.call(target, s) ? String(target[s]) : null;
        };
        if (prop === "setItem") return function (key, val) {
          var s = String(key), v = String(val);
          if (s === "length") return;
          target[s] = v;
          if (orig) { try { orig.setItem(s, v); } catch (_) {} }
        };
        if (prop === "removeItem") return function (key) {
          var s = String(key);
          delete target[s];
          if (orig) { try { orig.removeItem(s); } catch (_) {} }
        };
        if (prop === "clear") return function () {
          Object.keys(target).forEach(function (k) { delete target[k]; });
          if (orig) { try { orig.clear(); } catch (_) {} }
        };
        return Object.prototype.hasOwnProperty.call(target, prop) ? target[prop] : undefined;
      },
      set: function (target, prop, val) {
        var s = String(prop);
        if (s === "length" || s === "key" || s === "getItem" || s === "setItem" || s === "removeItem" || s === "clear") {
          return true;
        }
        var v = String(val);
        target[s] = v;
        if (orig) { try { orig.setItem(s, v); } catch (_) {} }
        return true;
      },
      deleteProperty: function (target, prop) {
        var s = String(prop);
        delete target[s];
        if (orig) { try { orig.removeItem(s); } catch (_) {} }
        return true;
      },
      ownKeys: function (target) {
        return Object.keys(target);
      },
      getOwnPropertyDescriptor: function (target, prop) {
        if (Object.prototype.hasOwnProperty.call(target, prop)) {
          return { enumerable: true, configurable: true, value: target[prop] };
        }
        return undefined;
      }
    });
    Object.defineProperty(window, "localStorage", {
      value: safeStorage,
      configurable: true
    });
  } catch (e) {
    console.error("[AgniDevToolsShim] " + (e && e.message ? e.message : e));
  }
})();
"""
    }
}
