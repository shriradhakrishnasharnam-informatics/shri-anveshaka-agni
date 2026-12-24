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
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Embedded loopback (127.0.0.1) HTTP + RFC 6455 WebSocket CDP Bridge.
 * Serves bundled Chrome DevTools Frontend assets from assets/devtools/
 * and pairs DevTools Frontend WebSocket sessions (/cdp/<tabId>) with
 * the privileged built-in GeckoView WebExtension native messaging port.
 */
class DevToolsBridgeServer(
    private val context: Context,
    private val tabListProvider: () -> List<TabTarget>,
    private val onCdpCommand: (channelId: String, tabId: String, message: JSONObject) -> Unit
) {
    data class TabTarget(val id: String, val title: String, val url: String)

    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var executor: ExecutorService? = null
    private val channels = ConcurrentHashMap<String, WsClient>()
    private val tabChannels = ConcurrentHashMap<String, MutableSet<String>>()

    @Volatile
    var port: Int = 0
        private set

    fun startAsync() {
        if (running.get()) return
        val pool = executor ?: Executors.newCachedThreadPool().also { executor = it }
        pool.execute { start() }
    }

    @Synchronized
    fun start(): Int {
        if (running.get()) return port
        return runCatching {
            val socket = ServerSocket(0, 32, InetAddress.getByName("127.0.0.1"))
            serverSocket = socket
            port = socket.localPort
            running.set(true)
            val pool = executor ?: Executors.newCachedThreadPool().also { executor = it }
            pool.execute { acceptLoop(socket, pool) }
            Log.i(TAG, "DevTools CDP bridge listening on 127.0.0.1:$port")
            port
        }.getOrElse { err ->
            Log.w(TAG, "DevTools bridge failed to bind loopback port: ${err.message}", err)
            running.set(false)
            port = 0
            0
        }
    }

    fun stop() {
        running.set(false)
        channels.values.forEach { runCatching { it.close() } }
        channels.clear()
        tabChannels.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { executor?.shutdownNow() }
        executor = null
        port = 0
    }

    fun hasBundledFrontend(): Boolean {
        return runCatching {
            context.assets.open("devtools/front_end/devtools_app.html").use { true }
        }.getOrDefault(false)
    }

    fun buildDevToolsUrl(tabId: String): String {
        val activePort = if (port > 0) port else start()
        if (activePort <= 0) return "about:blank"
        return if (hasBundledFrontend()) {
            "http://127.0.0.1:$activePort/front_end/devtools_app.html?ws=127.0.0.1:$activePort/cdp/$tabId"
        } else {
            "http://127.0.0.1:$activePort/fallback?tabId=$tabId"
        }
    }

    fun sendResponseToChannel(channelId: String, payload: JSONObject) {
        channels[channelId]?.sendText(payload.toString())
    }

    fun broadcastCdpEvent(tabUrl: String, method: String, params: JSONObject) {
        val event = JSONObject()
            .put("method", method)
            .put("params", params)
            .toString()

        val targets = tabListProvider()
        val matchedIds = targets.filter { target ->
            tabUrl.isBlank() || target.url == tabUrl ||
                (tabUrl.startsWith("http") && target.url.startsWith("http") &&
                    runCatching { java.net.URI(target.url).host == java.net.URI(tabUrl).host }.getOrDefault(false))
        }.map { it.id }.toSet()

        val recipients = if (matchedIds.isEmpty()) {
            channels.values
        } else {
            matchedIds.flatMap { tabChannels[it].orEmpty() }.mapNotNull { channels[it] }
        }
        recipients.forEach { it.sendText(event) }
    }

    private fun acceptLoop(server: ServerSocket, pool: ExecutorService) {
        while (running.get()) {
            try {
                val client = server.accept()
                pool.execute { handleClient(client) }
            } catch (_: Exception) {
                if (!running.get()) break
            }
        }
    }

    private fun handleClient(socket: Socket) {
        try {
            socket.soTimeout = 0
            val input = BufferedInputStream(socket.getInputStream())
            val output = BufferedOutputStream(socket.getOutputStream())
            val headers = readHttpHeaders(input) ?: return
            val requestLine = headers.firstOrNull() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val rawPath = parts[1]
            val path = rawPath.substringBefore("?")

            val headerMap = mutableMapOf<String, String>()
            headers.drop(1).forEach { line ->
                val idx = line.indexOf(":")
                if (idx > 0) {
                    headerMap[line.substring(0, idx).trim().lowercase()] =
                        line.substring(idx + 1).trim()
                }
            }

            // WebSocket upgrade for /cdp/<tabId>
            if (path.startsWith("/cdp/") &&
                headerMap["upgrade"]?.equals("websocket", ignoreCase = true) == true
            ) {
                val key = headerMap["sec-websocket-key"] ?: return
                val tabId = path.removePrefix("/cdp/").substringBefore("/")
                handleWebSocket(socket, input, output, key, tabId)
                return
            }

            when {
                path == "/json/list" || path == "/json" -> {
                    val arr = JSONArray()
                    tabListProvider().forEach { tab ->
                        arr.put(
                            JSONObject()
                                .put("description", "Shri Anveshaka Agni GeckoView Tab")
                                .put("devtoolsFrontendUrl", "/front_end/devtools_app.html?ws=127.0.0.1:$port/cdp/${tab.id}")
                                .put("id", tab.id)
                                .put("title", tab.title)
                                .put("type", "page")
                                .put("url", tab.url)
                                .put("webSocketDebuggerUrl", "ws://127.0.0.1:$port/cdp/${tab.id}")
                        )
                    }
                    sendHttpResponse(output, 200, "OK", "application/json; charset=utf-8", arr.toString().toByteArray())
                }
                path == "/json/version" -> {
                    val obj = JSONObject()
                        .put("Browser", "ShriAnveshakaAgni/GeckoView")
                        .put("Protocol-Version", "1.3")
                        .put("User-Agent", "Mozilla/5.0 (Android; GeckoView) ShriAnveshakaAgni")
                        .put("webSocketDebuggerUrl", "ws://127.0.0.1:$port/cdp/default")
                    sendHttpResponse(output, 200, "OK", "application/json; charset=utf-8", obj.toString().toByteArray())
                }
                path == "/fallback" -> {
                    val html = buildFallbackHtml()
                    sendHttpResponse(output, 200, "OK", "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8))
                }
                path == "/favicon.ico" -> {
                    sendHttpResponse(output, 204, "No Content", "image/x-icon", ByteArray(0))
                }
                else -> serveAsset(output, path)
            }
        } catch (e: Exception) {
            Log.d(TAG, "Bridge client closed: ${e.message}")
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun serveAsset(output: OutputStream, requestPath: String) {
        val clean = requestPath.trimStart('/').replace("..", "")
        if (clean.isBlank()) {
            sendHttpResponse(output, 404, "Not Found", "text/plain", "Not Found".toByteArray())
            return
        }
        val assetPath = "devtools/$clean"
        val bytes = runCatching {
            context.assets.open(assetPath).use { it.readBytes() }
        }.getOrNull()
        if (bytes == null) {
            sendHttpResponse(output, 404, "Not Found", "text/plain", "Asset not found: $clean".toByteArray())
            return
        }
        sendHttpResponse(output, 200, "OK", guessMimeType(clean), bytes)
    }

    private fun handleWebSocket(
        socket: Socket,
        input: InputStream,
        output: OutputStream,
        secKey: String,
        tabId: String
    ) {
        val acceptHash = MessageDigest.getInstance("SHA-1")
            .digest((secKey + WS_GUID).toByteArray(Charsets.ISO_8859_1))
        val accept = Base64.encodeToString(acceptHash, Base64.NO_WRAP)

        val handshake = buildString {
            append("HTTP/1.1 101 Switching Protocols\r\n")
            append("Upgrade: websocket\r\n")
            append("Connection: Upgrade\r\n")
            append("Sec-WebSocket-Accept: ").append(accept).append("\r\n\r\n")
        }
        output.write(handshake.toByteArray(Charsets.ISO_8859_1))
        output.flush()

        val channelId = UUID.randomUUID().toString()
        val client = WsClient(socket, output)
        channels[channelId] = client
        tabChannels.computeIfAbsent(tabId) { ConcurrentHashMap.newKeySet() }.add(channelId)

        try {
            while (running.get() && !socket.isClosed) {
                val frame = readWsFrame(input) ?: break
                when (frame.opcode) {
                    0x8 -> break // Close
                    0x9 -> client.sendFrame(0xA, frame.payload) // Ping -> Pong
                    0x1 -> {
                        val text = frame.payload.toString(Charsets.UTF_8)
                        val msg = runCatching { JSONObject(text) }.getOrNull() ?: continue
                        val id = msg.optInt("id", -1)
                        val method = msg.optString("method")
                        // Answer discovery / Target bootstrap locally so DevTools Frontend attaches immediately
                        if (handleBootstrapMethod(client, id, method, tabId)) continue
                        onCdpCommand(channelId, tabId, msg)
                    }
                }
            }
        } finally {
            channels.remove(channelId)
            tabChannels[tabId]?.remove(channelId)
            client.close()
        }
    }

    private fun handleBootstrapMethod(client: WsClient, id: Int, method: String, tabId: String): Boolean {
        if (id < 0) return false
        val reply = when (method) {
            "Target.getTargets" -> JSONObject().put(
                "targetInfos",
                JSONArray().apply {
                    tabListProvider().forEach { t ->
                        put(
                            JSONObject()
                                .put("targetId", t.id)
                                .put("type", "page")
                                .put("title", t.title)
                                .put("url", t.url)
                                .put("attached", t.id == tabId)
                        )
                    }
                }
            )
            "Target.setAutoAttach", "Target.setDiscoverTargets", "Log.enable", "Audits.enable",
            "Debugger.enable", "Inspector.enable", "Emulation.setFocusEmulationEnabled",
            "Emulation.setTouchEmulationEnabled", "Profiler.enable", "HeapProfiler.enable",
            "Performance.enable" -> JSONObject()
            "Browser.getVersion" -> JSONObject()
                .put("protocolVersion", "1.3")
                .put("product", "ShriAnveshakaAgni/GeckoView")
                .put("userAgent", "Mozilla/5.0 (Android; GeckoView) ShriAnveshakaAgni")
            else -> return false
        }
        client.sendText(JSONObject().put("id", id).put("result", reply).toString())
        return true
    }

    private fun readHttpHeaders(input: InputStream): List<String>? {
        val lines = mutableListOf<String>()
        val buf = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) return if (lines.isEmpty()) null else lines
            if (b == '\n'.code) {
                val line = buf.toString(Charsets.ISO_8859_1.name()).trimEnd('\r')
                buf.reset()
                if (line.isEmpty()) break
                lines.add(line)
            } else {
                buf.write(b)
                if (buf.size() > 16_384) return null
            }
        }
        return lines
    }

    private fun sendHttpResponse(
        output: OutputStream,
        status: Int,
        reason: String,
        contentType: String,
        body: ByteArray
    ) {
        val headers = buildString {
            append("HTTP/1.1 $status $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Cache-Control: no-cache\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(headers.toByteArray(Charsets.ISO_8859_1))
        if (body.isNotEmpty()) output.write(body)
        output.flush()
    }

    private fun readWsFrame(input: InputStream): WsFrame? {
        val b1 = input.read()
        val b2 = input.read()
        if (b1 == -1 || b2 == -1) return null
        val opcode = b1 and 0x0F
        val masked = (b2 and 0x80) != 0
        var length = (b2 and 0x7F).toLong()
        if (length == 126L) {
            val hi = input.read()
            val lo = input.read()
            if (hi == -1 || lo == -1) return null
            length = ((hi shl 8) or lo).toLong()
        } else if (length == 127L) {
            length = 0L
            for (i in 0 until 8) {
                val next = input.read()
                if (next == -1) return null
                length = (length shl 8) or next.toLong()
            }
        }
        if (length > 16 * 1024 * 1024) return null
        val mask = ByteArray(4)
        if (masked) {
            if (!readFully(input, mask)) return null
        }
        val payload = ByteArray(length.toInt())
        if (payload.isNotEmpty() && !readFully(input, payload)) return null
        if (masked) {
            for (i in payload.indices) {
                payload[i] = (payload[i].toInt() xor mask[i % 4].toInt()).toByte()
            }
        }
        return WsFrame(opcode, payload)
    }

    private fun readFully(input: InputStream, dest: ByteArray): Boolean {
        var read = 0
        while (read < dest.size) {
            val n = input.read(dest, read, dest.size - read)
            if (n == -1) return false
            read += n
        }
        return true
    }

    private fun guessMimeType(path: String): String = when {
        path.endsWith(".html") -> "text/html; charset=utf-8"
        path.endsWith(".js") || path.endsWith(".mjs") -> "application/javascript; charset=utf-8"
        path.endsWith(".css") -> "text/css; charset=utf-8"
        path.endsWith(".json") -> "application/json; charset=utf-8"
        path.endsWith(".svg") -> "image/svg+xml"
        path.endsWith(".png") -> "image/png"
        path.endsWith(".jpg") || path.endsWith(".jpeg") -> "image/jpeg"
        path.endsWith(".woff2") -> "font/woff2"
        path.endsWith(".wasm") -> "application/wasm"
        else -> "application/octet-stream"
    }

    private fun buildFallbackHtml(): String = """
        <!DOCTYPE html>
        <!--
          Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
          Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics

          SPDX-License-Identifier: AGPL-3.0-or-later
          See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
        -->
        <html lang="en">
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width,initial-scale=1" />
          <title>Shri Anveshaka Agni — DevTools Console</title>
          <style>
            body { margin:0; font-family: system-ui, monospace; background:#141110; color:#FFF8E1; }
            header { padding:10px 14px; background:#231B18; border-bottom:1px solid #FFD54F44; display:flex; gap:8px; align-items:center; flex-wrap:wrap; }
            button { background:#D84315; color:#FFF8E1; border:none; padding:6px 12px; border-radius:6px; cursor:pointer; font-weight:600; }
            button.sec { background:#3E322D; }
            #log { padding:10px 14px; font-size:12px; line-height:1.5; max-height:62vh; overflow:auto; white-space:pre-wrap; }
            .ev { border-bottom:1px solid #ffffff12; padding:4px 0; }
            .err { color:#FF8A80; } .warn { color:#FFD54F; } .net { color:#80CBC4; }
            footer { position:fixed; bottom:0; left:0; right:0; display:flex; gap:6px; padding:8px; background:#1F1815; border-top:1px solid #ffffff22; }
            input { flex:1; background:#0F0C0B; color:#FFF8E1; border:1px solid #5D4A42; border-radius:6px; padding:8px; font-family:monospace; }
          </style>
        </head>
        <body>
          <header>
            <strong>Shri DevTools CDP Bridge</strong>
            <button onclick="send('DOM.getDocument',{depth:2})">DOM</button>
            <button class="sec" onclick="send('Network.getCookies',{})">Cookies</button>
            <button class="sec" onclick="send('DOMStorage.getDOMStorageItems',{storageId:{isLocalStorage:true}})">Storage</button>
            <button class="sec" onclick="document.getElementById('log').innerHTML=''">Clear</button>
          </header>
          <div id="log"></div>
          <footer>
            <input id="expr" placeholder="Evaluate JS in active tab (e.g. document.title)" />
            <button onclick="evalJs()">Run</button>
          </footer>
          <script>
            const params = new URLSearchParams(location.search);
            const tabId = params.get('tabId') || 'default';
            const ws = new WebSocket('ws://127.0.0.1:' + location.port + '/cdp/' + tabId);
            const logEl = document.getElementById('log');
            let seq = 1;
            function add(text, cls) {
              const d = document.createElement('div');
              d.className = 'ev ' + (cls || '');
              d.textContent = text;
              logEl.appendChild(d);
              logEl.scrollTop = logEl.scrollHeight;
            }
            function send(method, params) {
              ws.send(JSON.stringify({ id: seq++, method, params: params || {} }));
            }
            function evalJs() {
              const v = document.getElementById('expr').value.trim();
              if (!v) return;
              send('Runtime.evaluate', { expression: v });
            }
            ws.onopen = () => {
              add('Connected to local CDP bridge for tab: ' + tabId);
              send('Runtime.enable', {}); send('Network.enable', {}); send('DOM.enable', {});
            };
            ws.onmessage = (e) => {
              const m = JSON.parse(e.data);
              if (m.method === 'Network.requestWillBeSent') {
                add('[NET] ' + m.params.request.method + ' ' + m.params.request.url, 'net');
              } else if (m.method === 'Runtime.consoleAPICalled') {
                const args = (m.params.args || []).map(a => a.value != null ? a.value : a.description).join(' ');
                add('[CONSOLE:' + m.params.type + '] ' + args, m.params.type === 'error' ? 'err' : m.params.type === 'warning' ? 'warn' : '');
              } else if (m.method === 'Runtime.exceptionThrown') {
                add('[EXCEPTION] ' + m.params.exceptionDetails.text, 'err');
              } else if (m.result) {
                add('[RESULT #' + m.id + '] ' + JSON.stringify(m.result).slice(0, 600));
              }
            };
          </script>
        </body>
        </html>
    """.trimIndent()

    private class WsClient(private val socket: Socket, private val output: OutputStream) {
        private val writeLock = Any()

        fun sendText(text: String) {
            sendFrame(0x1, text.toByteArray(Charsets.UTF_8))
        }

        fun sendFrame(opcode: Int, payload: ByteArray) {
            synchronized(writeLock) {
                runCatching {
                    output.write(0x80 or (opcode and 0x0F))
                    when {
                        payload.size <= 125 -> output.write(payload.size)
                        payload.size <= 65_535 -> {
                            output.write(126)
                            output.write((payload.size shr 8) and 0xFF)
                            output.write(payload.size and 0xFF)
                        }
                        else -> {
                            output.write(127)
                            val len = payload.size.toLong()
                            for (shift in 56 downTo 0 step 8) {
                                output.write(((len shr shift) and 0xFF).toInt())
                            }
                        }
                    }
                    if (payload.isNotEmpty()) output.write(payload)
                    output.flush()
                }
            }
        }

        fun close() {
            runCatching { socket.close() }
        }
    }

    private class WsFrame(val opcode: Int, val payload: ByteArray)

    companion object {
        private const val TAG = "ShriDevToolsBridge"
        private const val WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
    }
}
