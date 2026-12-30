/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.BuildConfig
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.crash.CrashLogger
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserSettings
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DeveloperGate
import org.json.JSONObject

@Composable
fun InternalDeveloperPage(
    route: String,
    settings: BrowserSettings,
    openTabCount: Int,
    vpnBadgeText: String,
    extensionCount: Int,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onOpenRoute: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("version", "flags", "config", "support", "memory").forEach { tab ->
                    if (tab == route) {
                        Button(onClick = {}) { Text(tab, fontSize = 11.sp) }
                    } else {
                        TextButton(onClick = { onOpenRoute("agni://$tab") }) { Text(tab, fontSize = 11.sp) }
                    }
                }
            }

            when (route) {
                "version" -> VersionPageContent(settings, vpnBadgeText)
                "flags" -> FlagsPageContent(settings, onUpdateSettings, onToast)
                "config" -> ConfigPageContent(settings, onUpdateSettings, onToast)
                "networking" -> NetworkingPageContent(settings, vpnBadgeText)
                "memory" -> MemoryPageContent(openTabCount, extensionCount)
                else -> SupportPageContent(context, settings, openTabCount, extensionCount, vpnBadgeText)
            }
        }
    }
}

@Composable
private fun VersionPageContent(settings: BrowserSettings, vpnBadgeText: String) {
    val major = BuildConfig.GECKOVIEW_VERSION.substringBefore('.').ifBlank { "162" }
    val desktopUa = "Mozilla/5.0 (X11; Linux x86_64; rv:$major.0) Gecko/20100101 Firefox/$major.0"
    Text("agni://version — Shriradhakrishna Anveshaka Agni", style = MaterialTheme.typography.headlineSmall)
    InternalCard {
        InfoRow("Application", "Shriradhakrishna Anveshaka Agni")
        InfoRow("Version", BuildConfig.VERSION_NAME)
        InfoRow("GeckoView Engine", BuildConfig.GECKOVIEW_VERSION)
        InfoRow("Package ID", BuildConfig.APPLICATION_ID)
        InfoRow("Android OS", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        InfoRow("Supported ABIs", Build.SUPPORTED_ABIS.joinToString(", "))
        InfoRow("Desktop UA Override", desktopUa, mono = true)
        InfoRow("Active VPN / Routing", vpnBadgeText)
        InfoRow("DoH Mode", "${settings.dohMode.id} (${settings.dohPreset.label})")
        InfoRow("Source Repository", BuildConfig.SOURCE_URL, mono = true)
    }
}

@Composable
private fun FlagsPageContent(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onToast: (String) -> Unit
) {
    val flagJson = remember(settings.featureFlagsJson) {
        runCatching { JSONObject(settings.featureFlagsJson) }.getOrDefault(JSONObject())
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("agni://flags", style = MaterialTheme.typography.headlineSmall)
        OutlinedButton(onClick = {
            onUpdateSettings { it.copy(featureFlagsJson = "{}") }
            onToast("All feature flags reset to defaults")
        }) {
            Icon(Icons.Outlined.Restore, null)
            Text(" Reset All")
        }
    }
    InternalCard {
        DeveloperGate.DEFAULT_FLAGS.forEachIndexed { idx, spec ->
            if (idx > 0) HorizontalDivider()
            val current = if (flagJson.has(spec.key)) flagJson.optBoolean(spec.key, spec.defaultValue) else spec.defaultValue
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(spec.title, fontWeight = FontWeight.SemiBold)
                    Text(spec.description, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Key: ${spec.key} (default: ${spec.defaultValue})", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                Switch(
                    checked = current,
                    onCheckedChange = { checked ->
                        val next = runCatching { JSONObject(settings.featureFlagsJson) }.getOrDefault(JSONObject())
                        next.put(spec.key, checked)
                        onUpdateSettings { it.copy(featureFlagsJson = next.toString()) }
                    }
                )
            }
        }
    }
}

@Composable
private fun ConfigPageContent(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onToast: (String) -> Unit
) {
    var filter by remember { mutableStateOf("") }
    var newKey by remember { mutableStateOf("") }
    var newVal by remember { mutableStateOf("") }
    val obj = remember(settings.customPrefsJson) {
        runCatching { JSONObject(settings.customPrefsJson) }.getOrDefault(JSONObject())
    }
    val keys = remember(obj, filter) {
        val list = mutableListOf<String>()
        obj.keys().forEach { k ->
            if (filter.isBlank() || k.contains(filter, true) || obj.optString(k).contains(filter, true)) {
                list.add(k)
            }
        }
        list.sorted()
    }

    Text("agni://config (about:config)", style = MaterialTheme.typography.headlineSmall)
    OutlinedTextField(
        value = filter,
        onValueChange = { filter = it },
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        placeholder = { Text("Search preference key or value…") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    InternalCard {
        Text("Add / Override Preference", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = newKey,
                onValueChange = { newKey = it },
                placeholder = { Text("pref.key.name") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = newVal,
                onValueChange = { newVal = it },
                placeholder = { Text("value") },
                singleLine = true,
                modifier = Modifier.weight(0.8f)
            )
            IconButton(onClick = {
                val k = newKey.trim()
                if (k.isNotEmpty()) {
                    val next = runCatching { JSONObject(settings.customPrefsJson) }.getOrDefault(JSONObject())
                    next.put(k, newVal.trim())
                    onUpdateSettings { it.copy(customPrefsJson = next.toString()) }
                    newKey = ""
                    newVal = ""
                    onToast("Saved $k")
                }
            }) {
                Icon(Icons.Outlined.Add, "Save preference")
            }
        }
        HorizontalDivider()
        if (keys.isEmpty()) {
            Text(
                "No custom preferences saved yet. Add a key above (read-only engine defaults are shown under Support / Version).",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            keys.forEach { k ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(k, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                        Text(obj.optString(k), fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = {
                        val next = runCatching { JSONObject(settings.customPrefsJson) }.getOrDefault(JSONObject())
                        next.remove(k)
                        onUpdateSettings { it.copy(customPrefsJson = next.toString()) }
                    }) {
                        Icon(Icons.Outlined.DeleteOutline, "Remove")
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun NetworkingPageContent(settings: BrowserSettings, vpnBadgeText: String) {
    Text("about:networking", style = MaterialTheme.typography.headlineSmall)
    InternalCard {
        InfoRow("VPN / Privacy Routing", vpnBadgeText)
        InfoRow("VPN Enabled", settings.vpnEnabled.toString())
        InfoRow("VPN Mode", settings.vpnMode.id)
        InfoRow("HTTPS-Only Mode", settings.httpsOnly.toString())
        InfoRow("DoH Mode", settings.dohMode.id)
        InfoRow("DoH URI", settings.dohUri, mono = true)
        InfoRow("Proxy Protocol", settings.proxyProtocol.id)
        InfoRow("Proxy Host:Port", if (settings.proxyHost.isBlank()) "None" else "${settings.proxyHost}:${settings.proxyPort}")
        InfoRow("Remote Proxy DNS", settings.proxyDns.toString())
    }
}

@Composable
private fun MemoryPageContent(openTabCount: Int, extensionCount: Int) {
    val rt = Runtime.getRuntime()
    val maxMb = rt.maxMemory() / (1024 * 1024)
    val totalMb = rt.totalMemory() / (1024 * 1024)
    val freeMb = rt.freeMemory() / (1024 * 1024)
    val usedMb = (totalMb - freeMb).coerceAtLeast(0)
    Text("about:memory", style = MaterialTheme.typography.headlineSmall)
    InternalCard {
        InfoRow("Open Tabs", openTabCount.toString())
        InfoRow("Installed WebExtensions", extensionCount.toString())
        InfoRow("JVM Heap Used", "$usedMb MB")
        InfoRow("JVM Heap Allocated", "$totalMb MB")
        InfoRow("JVM Heap Max", "$maxMb MB")
    }
}

@Composable
private fun SupportPageContent(
    context: android.content.Context,
    settings: BrowserSettings,
    openTabCount: Int,
    extensionCount: Int,
    vpnBadgeText: String
) {
    val crashLog = remember { CrashLogger.readCrashLog(context) }
    Text("about:support — Diagnostics", style = MaterialTheme.typography.headlineSmall)
    InternalCard {
        InfoRow("App Version", BuildConfig.VERSION_NAME)
        InfoRow("GeckoView", BuildConfig.GECKOVIEW_VERSION)
        InfoRow("Open Tabs", openTabCount.toString())
        InfoRow("Extensions", extensionCount.toString())
        InfoRow("VPN Status", vpnBadgeText)
        InfoRow("Tracking Protection", settings.trackingProtection.id)
        InfoRow("Remote Debugging", settings.remoteDebuggingEnabled.toString())
        InfoRow("Safe Mode Active", CrashLogger.isSafeModeActive.toString())
        Spacer(Modifier.height(4.dp))
        Text("Last Offline Crash Log", fontWeight = FontWeight.SemiBold)
        Text(
            text = crashLog?.take(2000) ?: "No crash logs recorded.",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InternalCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, mono: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            fontSize = 13.sp,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.Medium
        )
    }
}
