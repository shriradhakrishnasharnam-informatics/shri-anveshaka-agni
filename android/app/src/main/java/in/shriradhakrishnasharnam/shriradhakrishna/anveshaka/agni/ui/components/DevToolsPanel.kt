/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DevToolsDockMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.devtools.DevToolsState
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.devtools.DomNodeSnapshot
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.devtools.SourceAsset

private val DtEmber = Color(0xFFD9531E)
private val DtCrimson = Color(0xFF9E1B32)
private val DtGold = Color(0xFFF2C45A)
private val DtCream = Color(0xFFFFF6D5)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DevToolsPanel(
    state: DevToolsState,
    onEval: (String) -> Unit,
    onClearConsole: () -> Unit,
    onRefreshDom: () -> Unit,
    onLoadDomChildren: (Int) -> Unit,
    onSelectDomNode: (Int) -> Unit,
    onTogglePicker: () -> Unit,
    onEditDomStyle: (Int, String) -> Unit,
    onEditDomText: (Int, String) -> Unit,
    onDeleteDomNode: (Int) -> Unit,
    onSelectNetwork: (String) -> Unit,
    onClearNetwork: () -> Unit,
    onNetworkOptions: (Boolean, Boolean) -> Unit,
    onRefreshSources: () -> Unit,
    onOpenSource: (SourceAsset) -> Unit,
    onRefreshStorage: () -> Unit,
    onSetStorage: (scope: String, key: String, value: String) -> Unit,
    onDeleteStorage: (scope: String, key: String) -> Unit,
    onRunSelfTest: () -> Unit,
    onCopyText: (String) -> Unit,
    onCycleDock: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    frontendUrl: String? = null,
    reloadToken: Long = 0L,
    isOnWebPage: Boolean = true,
    dockMode: DevToolsDockMode = DevToolsDockMode.BOTTOM,
    onSetDockMode: (DevToolsDockMode) -> Unit = { onCycleDock() },
    onReloadDesktop: () -> Unit = {}
) {
    var useDesktopFrontend by remember { mutableStateOf(true) }
    var tabIdx by remember { mutableIntStateOf(0) }
    val tabs = listOf("Console", "Elements", "Network", "Sources", "Storage")
    val bridgeConnected by state.bridgeConnected.collectAsState()
    val selfTest by state.selfTest.collectAsState()
    var showSelfTest by remember { mutableStateOf(false) }

    Surface(
        color = Color(0xFF141110),
        contentColor = Color(0xFFF6ECE6),
        modifier = modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Brush.horizontalGradient(listOf(DtEmber, DtGold, DtCrimson)))
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF211216))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = if (bridgeConnected) Color(0xFF81C784) else DtGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (bridgeConnected) "Shriradhakrishna DevTools" else "Starting…",
                    color = DtCream,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))

                DockPill("Desktop", useDesktopFrontend) { useDesktopFrontend = true }
                Spacer(Modifier.width(4.dp))
                DockPill("Lite", !useDesktopFrontend) { useDesktopFrontend = false }
                Spacer(Modifier.width(10.dp))

                DockPill("Half", dockMode == DevToolsDockMode.BOTTOM) { onSetDockMode(DevToolsDockMode.BOTTOM) }
                Spacer(Modifier.width(4.dp))
                DockPill("Side", dockMode == DevToolsDockMode.SIDE) { onSetDockMode(DevToolsDockMode.SIDE) }
                Spacer(Modifier.width(4.dp))
                DockPill("Full", dockMode == DevToolsDockMode.FULL_SHEET) { onSetDockMode(DevToolsDockMode.FULL_SHEET) }
                Spacer(Modifier.width(6.dp))

                if (!useDesktopFrontend) {
                    TextButton(onClick = { showSelfTest = true; onRunSelfTest() }) {
                        Text("Test", fontSize = 11.sp, color = DtGold)
                    }
                } else {
                    IconButton(onClick = onReloadDesktop, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Refresh, "Reconnect DevTools", tint = DtGold, modifier = Modifier.size(17.dp))
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, "Close DevTools", tint = DtCream, modifier = Modifier.size(18.dp))
                }
            }

            if (useDesktopFrontend) {
                DesktopDevToolsFrontendView(
                    frontendUrl = frontendUrl,
                    reloadToken = reloadToken,
                    isOnWebPage = isOnWebPage,
                    onCopyText = onCopyText,
                    onSwitchToLite = { useDesktopFrontend = false },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            } else {
                if (showSelfTest) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF261F1B)),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        val res = selfTest
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        ) {
                            if (res == null) {
                                Text("Running diagnostic self-test…", fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                            } else {
                                Column(modifier = Modifier.weight(1f)) {
                                    DiagRow("Background Port", res.bgOk)
                                    DiagRow("Content Port", res.contentOk)
                                    DiagRow("JS eval('2+2') === 4 (got ${res.evalVal})", res.evalOk)
                                    Text(
                                        "Network: ${res.networkCount} req • DOM: ${res.domCount} nodes • proxy API: ${res.hasProxyApi}",
                                        fontSize = 11.sp,
                                        color = Color(0xFFD7C6BC),
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                            IconButton(onClick = { showSelfTest = false }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.Close, null, tint = Color(0xFFD7C6BC), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                TabRow(
                    selectedTabIndex = tabIdx,
                    containerColor = Color(0xFF1B1513),
                    contentColor = DtGold
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = tabIdx == idx,
                            onClick = {
                                tabIdx = idx
                                when (idx) {
                                    1 -> onRefreshDom()
                                    3 -> onRefreshSources()
                                    4 -> onRefreshStorage()
                                }
                            },
                            text = { Text(label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (tabIdx) {
                        0 -> ConsoleTab(state, onEval, onClearConsole, onCopyText)
                        1 -> ElementsTab(state, onRefreshDom, onLoadDomChildren, onSelectDomNode, onTogglePicker, onEditDomStyle, onEditDomText, onDeleteDomNode, onCopyText)
                        2 -> NetworkTab(state, onSelectNetwork, onClearNetwork, onNetworkOptions, onCopyText)
                        3 -> SourcesTab(state, onRefreshSources, onOpenSource, onCopyText)
                        4 -> StorageTab(state, onRefreshStorage, onSetStorage, onDeleteStorage)
                    }
                }
            }
        }
    }
}

@Composable
private fun DockPill(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) DtEmber else Color(0xFF391C26)
    ) {
        Text(
            text = label,
            color = if (active) Color.White else DtCream,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun DesktopDevToolsFrontendView(
    frontendUrl: String?,
    reloadToken: Long,
    isOnWebPage: Boolean,
    onCopyText: (String) -> Unit,
    onSwitchToLite: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isOnWebPage) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = modifier.padding(24.dp)
        ) {
            Icon(Icons.Rounded.Terminal, null, tint = DtGold, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Open any website (https://...) to inspect live DOM, Console, Network & Storage.",
                color = DtCream,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onSwitchToLite) {
                Text("Open Native Lite Inspector", fontSize = 12.sp, color = DtGold)
            }
        }
        return
    }

    if (frontendUrl.isNullOrBlank()) {
        Box(contentAlignment = Alignment.Center, modifier = modifier) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = DtGold, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(8.dp))
                Text("Starting Desktop DevTools server…", color = DtCream, fontSize = 12.sp)
            }
        }
        return
    }

    val loadTarget = remember(frontendUrl, reloadToken) {
        if (reloadToken > 0L) "$frontendUrl&_r=$reloadToken" else frontendUrl
    }
    var lastLoaded by remember { mutableStateOf("") }
    var webViewError by remember(loadTarget) { mutableStateOf<String?>(null) }

    Column(modifier = modifier) {
        val err = webViewError
        if (!err.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF3E1818))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = err,
                    color = Color(0xFFFFB4AB),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onCopyText(err) }) {
                    Text("Copy", fontSize = 10.sp, color = DtGold)
                }
                TextButton(onClick = onSwitchToLite) {
                    Text("Lite", fontSize = 10.sp, color = DtCream)
                }
            }
        }

        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(AndroidColor.parseColor("#202124"))
                    webViewClient = object : WebViewClient() {
                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                webViewError = "Load error: ${error?.description ?: "unknown"}"
                            }
                        }

                        override fun onReceivedHttpError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            errorResponse: WebResourceResponse?
                        ) {
                            val urlStr = request?.url?.path.orEmpty()
                            val code = errorResponse?.statusCode ?: 0
                            if (code >= 400 && (request?.isForMainFrame == true || urlStr.endsWith(".js"))) {
                                webViewError = "HTTP $code on $urlStr"
                            }
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(cm: ConsoleMessage?): Boolean {
                            if (cm?.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                val src = cm.sourceId().substringAfterLast('/')
                                webViewError = "JS Error ($src:${cm.lineNumber()}): ${cm.message()}"
                            }
                            return super.onConsoleMessage(cm)
                        }
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        allowFileAccess = true
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        cacheMode = WebSettings.LOAD_NO_CACHE
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    }
                    lastLoaded = loadTarget
                    loadUrl(loadTarget)
                }
            },
            update = { view ->
                if (lastLoaded != loadTarget) {
                    lastLoaded = loadTarget
                    view.loadUrl(loadTarget)
                }
            }
        )
    }
}

@Composable
private fun DiagRow(label: String, ok: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
            null,
            tint = if (ok) Color(0xFF81C784) else Color(0xFFFF8A80),
            modifier = Modifier.size(14.dp)
        )
        Text(label, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = if (ok) Color(0xFF81C784) else Color(0xFFFF8A80))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConsoleTab(
    state: DevToolsState,
    onEval: (String) -> Unit,
    onClear: () -> Unit,
    onCopyText: (String) -> Unit
) {
    val entries by state.consoleEntries.collectAsState()
    val history by state.commandHistory.collectAsState()
    var expr by remember { mutableStateOf("") }
    var historyIdx by remember { mutableIntStateOf(-1) }
    var filterLevel by remember { mutableStateOf("all") }
    var multiline by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val filtered = entries.filter { e ->
        filterLevel == "all" ||
            (filterLevel == "log" && (e.level == "log" || e.level == "info" || e.level == "result" || e.level == "input")) ||
            (filterLevel == "warn" && e.level == "warn") ||
            (filterLevel == "error" && e.level == "error")
    }

    LaunchedEffect(filtered.size) {
        if (filtered.isNotEmpty()) runCatching { listState.animateScrollToItem(filtered.lastIndex) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            listOf("all" to "All", "log" to "Log", "warn" to "Warn", "error" to "Error").forEach { (id, lbl) ->
                FilterChip(selected = filterLevel == id, onClick = { filterLevel = id }, label = { Text(lbl, fontSize = 11.sp) })
            }
            TextButton(onClick = { multiline = !multiline }) {
                Text(if (multiline) "1-Line" else "Multi", fontSize = 11.sp, color = DtGold)
            }
            IconButton(onClick = { onCopyText(filtered.joinToString("\n") { "[${it.level}] ${it.text}" }) }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.ContentCopy, "Copy all", tint = Color(0xFFD7C6BC), modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onClear, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Delete, "Clear", tint = Color(0xFFD7C6BC), modifier = Modifier.size(16.dp))
            }
        }

        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp)) {
            items(filtered, key = { it.id }) { e ->
                val color = when (e.level) {
                    "error" -> Color(0xFFFF8A80)
                    "warn" -> DtGold
                    "input" -> Color(0xFFFFAB70)
                    "result" -> Color(0xFF80CBC4)
                    else -> Color(0xFFF6ECE6)
                }
                Text(e.text, color = color, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().background(Color(0xFF1F1916)).padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            TextButton(
                onClick = {
                    if (history.isNotEmpty()) {
                        historyIdx = if (historyIdx <= 0) history.lastIndex else historyIdx - 1
                        expr = history[historyIdx]
                    }
                },
                modifier = Modifier.width(34.dp)
            ) { Text("↑", color = DtGold) }
            TextButton(
                onClick = {
                    if (history.isNotEmpty() && historyIdx >= 0) {
                        historyIdx = (historyIdx + 1) % history.size
                        expr = history[historyIdx]
                    }
                },
                modifier = Modifier.width(34.dp)
            ) { Text("↓", color = DtGold) }

            OutlinedTextField(
                value = expr,
                onValueChange = { expr = it },
                placeholder = { Text("JS expression (try: help or document.title)", fontSize = 12.sp) },
                singleLine = !multiline,
                maxLines = if (multiline) 4 else 1,
                keyboardOptions = KeyboardOptions(imeAction = if (multiline) ImeAction.Default else ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    val toRun = expr
                    if (toRun.isNotBlank()) { onEval(toRun); expr = ""; historyIdx = -1 }
                }),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                val toRun = expr
                if (toRun.isNotBlank()) { onEval(toRun); expr = ""; historyIdx = -1 }
            }) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Run", tint = DtGold)
            }
        }
    }
}

@Composable
private fun ElementsTab(
    state: DevToolsState,
    onRefresh: () -> Unit,
    onLoadChildren: (Int) -> Unit,
    onSelectNode: (Int) -> Unit,
    onTogglePicker: () -> Unit,
    onEditStyle: (Int, String) -> Unit,
    onEditText: (Int, String) -> Unit,
    onDeleteNode: (Int) -> Unit,
    onCopyText: (String) -> Unit
) {
    val root by state.domRoot.collectAsState()
    val selectedStyle by state.selectedStyle.collectAsState()
    val pickerActive by state.pickerActive.collectAsState()
    var styleEdit by remember(selectedStyle?.nodeId) { mutableStateOf(selectedStyle?.inlineCss.orEmpty()) }
    var textEdit by remember(selectedStyle?.nodeId) { mutableStateOf(selectedStyle?.textContent.orEmpty()) }
    var compFilter by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            OutlinedButton(onClick = onTogglePicker) {
                Icon(Icons.Rounded.MyLocation, null, tint = if (pickerActive) DtEmber else Color(0xFFF6ECE6), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (pickerActive) "Picking…" else "Inspect", fontSize = 11.sp)
            }
            OutlinedButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Refresh", fontSize = 11.sp)
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(modifier = Modifier.weight(1.1f).fillMaxSize().padding(horizontal = 6.dp)) {
                val r = root
                if (r == null) {
                    item { Text("Tap Refresh or open a webpage to inspect DOM.", fontSize = 12.sp, modifier = Modifier.padding(12.dp)) }
                } else {
                    item { DomNodeRow(r, 0, onLoadChildren, onSelectNode) }
                }
            }

            Box(modifier = Modifier.width(1.dp).fillMaxSize().background(Color.White.copy(alpha = 0.1f)))

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f).fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)
            ) {
                val st = selectedStyle
                if (st == null) {
                    Text("Tap a DOM node or use Inspect picker.", fontSize = 12.sp, color = Color(0xFFD7C6BC))
                } else {
                    Text("<${st.tag}>  ${st.selector}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DtGold, fontFamily = FontFamily.Monospace)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        TextButton(onClick = { onCopyText(st.selector) }) { Text("Copy Selector", fontSize = 10.sp) }
                        TextButton(onClick = { onCopyText(st.xpath) }) { Text("XPath", fontSize = 10.sp) }
                        TextButton(onClick = { onCopyText(st.outerHtml) }) { Text("HTML", fontSize = 10.sp) }
                        TextButton(onClick = { onDeleteNode(st.nodeId) }) { Text("Delete", fontSize = 10.sp, color = Color(0xFFFF8A80)) }
                    }
                    OutlinedTextField(value = styleEdit, onValueChange = { styleEdit = it }, label = { Text("Inline style", fontSize = 11.sp) }, singleLine = false, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { onEditStyle(st.nodeId, styleEdit) }) { Text("Apply CSS", fontSize = 11.sp) }
                    OutlinedTextField(value = textEdit, onValueChange = { textEdit = it }, label = { Text("textContent", fontSize = 11.sp) }, singleLine = false, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { onEditText(st.nodeId, textEdit) }) { Text("Apply Text", fontSize = 11.sp) }
                    if (st.skippedCrossOrigin > 0) {
                        Text("Note: ${st.skippedCrossOrigin} cross-origin stylesheet(s) skipped (CORS).", fontSize = 10.sp, color = Color(0xFFFFB74D))
                    }
                    Text("Computed Styles:", fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                    OutlinedTextField(value = compFilter, onValueChange = { compFilter = it }, placeholder = { Text("Filter property…", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    st.computed
                        .filter { compFilter.isBlank() || it.first.contains(compFilter, true) || it.second.contains(compFilter, true) }
                        .take(60)
                        .forEach { (k, v) ->
                            Text("$k: $v", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF80CBC4))
                        }
                }
            }
        }
    }
}

@Composable
private fun DomNodeRow(
    node: DomNodeSnapshot,
    depth: Int,
    onLoadChildren: (Int) -> Unit,
    onSelectNode: (Int) -> Unit
) {
    Column(modifier = Modifier.padding(start = (depth * 10).coerceAtMost(90).dp)) {
        val label = when (node.nodeType) {
            3 -> "\"${node.text}\""
            8 -> node.tag
            else -> buildString {
                append("<").append(node.tag)
                if (node.idAttr.isNotBlank()) append(" #").append(node.idAttr)
                if (node.classAttr.isNotBlank()) append(" .").append(node.classAttr.split(" ").take(2).joinToString("."))
                append(">")
            }
        }
        val color = when (node.nodeType) {
            3 -> Color(0xFFD7C6BC)
            8 -> Color(0xFF8D6E63)
            else -> Color(0xFFFFAB70)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onSelectNode(node.nodeId)
                    if (node.childCount > 0 && node.children.isEmpty()) onLoadChildren(node.nodeId)
                }
                .padding(vertical = 2.dp)
        ) {
            Text(if (node.childCount > 0 && node.children.isEmpty()) "▸ " else if (node.children.isNotEmpty()) "▾ " else "  ", color = DtGold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Text(label, color = color, fontSize = 11.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        node.children.forEach { child -> DomNodeRow(child, depth + 1, onLoadChildren, onSelectNode) }
    }
}

@Composable
private fun NetworkTab(
    state: DevToolsState,
    onSelectRequest: (String) -> Unit,
    onClear: () -> Unit,
    onOptions: (preserveLog: Boolean, disableCache: Boolean) -> Unit,
    onCopyText: (String) -> Unit
) {
    val entries by state.networkEntries.collectAsState()
    val detail by state.networkDetail.collectAsState()
    val preserve by state.preserveLog.collectAsState()
    val disableCache by state.disableCache.collectAsState()
    var filterType by remember { mutableStateOf("all") }
    var search by remember { mutableStateOf("") }

    val filtered = entries.filter { e ->
        (filterType == "all" || e.type == filterType) && (search.isBlank() || e.url.contains(search, true))
    }.reversed()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            listOf("all" to "All", "fetch/xhr" to "XHR", "doc" to "Doc", "js" to "JS", "css" to "CSS", "img" to "Img").forEach { (id, lbl) ->
                FilterChip(selected = filterType == id, onClick = { filterType = id }, label = { Text(lbl, fontSize = 11.sp) })
            }
            Text("Preserve", fontSize = 11.sp)
            Switch(checked = preserve, onCheckedChange = { onOptions(it, disableCache) })
            Text("No Cache", fontSize = 11.sp)
            Switch(checked = disableCache, onCheckedChange = { onOptions(preserve, it) })
            IconButton(onClick = onClear, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Delete, "Clear", tint = Color(0xFFD7C6BC), modifier = Modifier.size(16.dp))
            }
        }
        OutlinedTextField(value = search, onValueChange = { search = it }, placeholder = { Text("Filter URL…", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp))
        Spacer(Modifier.height(4.dp))

        val sel = detail
        if (sel != null) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("${sel.method} ${sel.status} • ${sel.durationMs}ms", fontWeight = FontWeight.Bold, color = DtGold)
                    TextButton(onClick = { state.dismissNetworkDetail() }) { Text("Back") }
                }
                Text(sel.url, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onCopyText(sel.url) }) { Text("Copy URL", fontSize = 11.sp) }
                    OutlinedButton(onClick = {
                        val curl = buildString {
                            append("curl -X ").append(sel.method).append(" '").append(sel.url).append("'")
                            sel.requestHeaders.forEach { (k, v) -> append(" -H '").append(k).append(": ").append(v).append("'") }
                        }
                        onCopyText(curl)
                    }) { Text("Copy cURL", fontSize = 11.sp) }
                }
                Text("Response Headers", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                sel.responseHeaders.forEach { (k, v) -> Text("$k: $v", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF80CBC4)) }
                if (sel.requestPayload.isNotBlank()) {
                    Text("Payload", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Text(sel.requestPayload.take(4000), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                if (sel.responseBody.isNotBlank()) {
                    Text("Response Body", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Text(sel.responseBody.take(12000), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(filtered, key = { it.requestId }) { e ->
                    val statusColor = when {
                        e.error.isNotBlank() || e.status >= 400 -> Color(0xFFFF8A80)
                        e.status in 300..399 -> DtGold
                        e.status in 200..299 -> Color(0xFF81C784)
                        else -> Color(0xFFD7C6BC)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { onSelectRequest(e.requestId) }.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(if (e.status > 0) "${e.status}" else "…", color = statusColor, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(38.dp))
                        Text(e.method, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(42.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.path, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = FontFamily.Monospace)
                            Text("${e.host} • ${e.type} • ${e.durationMs}ms", fontSize = 10.sp, color = Color(0xFFD7C6BC))
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                }
            }
        }
    }
}

@Composable
private fun SourcesTab(
    state: DevToolsState,
    onRefresh: () -> Unit,
    onOpenSource: (SourceAsset) -> Unit,
    onCopyText: (String) -> Unit
) {
    val sources by state.sources.collectAsState()
    val active by state.activeSourceContent.collectAsState()
    var wrap by remember { mutableStateOf(false) }

    val opened = active
    if (opened != null) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().background(Color(0xFF1F1916)).padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(opened.first.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                TextButton(onClick = { wrap = !wrap }) { Text(if (wrap) "No Wrap" else "Wrap", fontSize = 11.sp) }
                IconButton(onClick = { onCopyText(opened.second) }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.ContentCopy, "Copy", tint = Color(0xFFD7C6BC), modifier = Modifier.size(16.dp))
                }
                TextButton(onClick = { state.clearActiveSource() }) { Text("Back", fontSize = 11.sp) }
            }
            val lines = remember(opened.second) { opened.second.lines() }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().let { if (wrap) it else it.horizontalScroll(rememberScrollState()) }.padding(8.dp)
            ) {
                items(lines.size) { idx ->
                    Row {
                        Text("${idx + 1}".padStart(4, ' ') + "  ", color = Color(0xFF8D6E63), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Text(lines[idx], color = Color(0xFFF6ECE6), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                OutlinedButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Refresh Sources", fontSize = 11.sp)
                }
            }
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(sources) { asset ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { onOpenSource(asset) }.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(asset.kind.uppercase(), color = DtGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(asset.title, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(asset.origin, fontSize = 10.sp, color = Color(0xFFD7C6BC), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                }
            }
        }
    }
}

@Composable
private fun StorageTab(
    state: DevToolsState,
    onRefresh: () -> Unit,
    onSetStorage: (scope: String, key: String, value: String) -> Unit,
    onDeleteStorage: (scope: String, key: String) -> Unit
) {
    val storage by state.storage.collectAsState()
    var scope by remember { mutableStateOf("local") }
    var newKey by remember { mutableStateOf("") }
    var newVal by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            FilterChip(selected = scope == "local", onClick = { scope = "local" }, label = { Text("localStorage (${storage.localStorage.size})", fontSize = 11.sp) })
            FilterChip(selected = scope == "session", onClick = { scope = "session" }, label = { Text("sessionStorage (${storage.sessionStorage.size})", fontSize = 11.sp) })
            FilterChip(selected = scope == "cookies", onClick = { scope = "cookies" }, label = { Text("Cookies (${storage.cookies.size})", fontSize = 11.sp) })
            FilterChip(selected = scope == "idb", onClick = { scope = "idb" }, label = { Text("IDB/Caches", fontSize = 11.sp) })
            IconButton(onClick = onRefresh, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Refresh, null, tint = DtGold, modifier = Modifier.size(16.dp))
            }
        }

        if (scope == "local" || scope == "session") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = newKey, onValueChange = { newKey = it }, label = { Text("key", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = newVal, onValueChange = { newVal = it }, label = { Text("value", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = {
                    if (newKey.isNotBlank()) { onSetStorage(scope, newKey.trim(), newVal); newKey = ""; newVal = "" }
                }) { Text("Set", fontSize = 11.sp) }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (scope) {
                "local" -> items(storage.localStorage) { (k, v) -> StorageRow(k, v) { onDeleteStorage("local", k) } }
                "session" -> items(storage.sessionStorage) { (k, v) -> StorageRow(k, v) { onDeleteStorage("session", k) } }
                "cookies" -> items(storage.cookies) { c ->
                    Text("${c["name"]}=${c["value"]} (${c["domain"]})", fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(vertical = 4.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                }
                "idb" -> {
                    item { Text("IndexedDB: ${storage.indexedDb.joinToString(", ").ifBlank { "(none)" }}", fontSize = 12.sp, modifier = Modifier.padding(4.dp)) }
                    item { Text("CacheStorage: ${storage.caches.joinToString(", ").ifBlank { "(none)" }}", fontSize = 12.sp, modifier = Modifier.padding(4.dp)) }
                }
            }
        }
    }
}

@Composable
private fun StorageRow(key: String, value: String, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(key, color = Color(0xFFFFAB70), fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Text(value.take(200), color = Color(0xFFF6ECE6), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Rounded.Delete, "Delete", tint = Color(0xFFFF8A80), modifier = Modifier.size(16.dp))
        }
    }
    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
}
