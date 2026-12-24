/*
 * Shriradhakrishnasharnam Informatics — Shri Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam / Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni.devtools

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class ConsoleEntry(
    val id: Long = nextId++,
    val level: String, // "input" | "result" | "log" | "info" | "warn" | "error" | "debug"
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
    val cookies: List<Map<String, String>> = emptyList(),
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

/**
 * State holder backing the native Material 3 DevTools suite.
 * Replaces the obsolete Chrome CDP loopback bridge completely.
 */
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
        val list = mutableListOf<Map<String, String>>()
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
