/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.R
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserSettings
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DoHMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DoHPreset
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ProxyProtocol
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.SiteVpnRule
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.VpnMode
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.VpnProviderPreset
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.vpn.EffectiveVpnState
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.vpn.VpnPrivacyManager
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.vpn.WireGuardConfig
import kotlinx.coroutines.launch
import java.net.URI

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VpnSheet(
    settings: BrowserSettings,
    vpnManager: VpnPrivacyManager,
    activeUrl: String,
    activeSiteRule: SiteVpnRule,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onSetSiteRule: (host: String, rule: SiteVpnRule) -> Unit,
    onPickWireGuardConf: () -> Unit,
    onShareWireGuardConf: (WireGuardConfig) -> Unit,
    onOpenUrl: (String) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val systemVpn by vpnManager.systemVpnActive.collectAsState()
    val orbotListening by vpnManager.orbotListening.collectAsState()
    val wgConfig by vpnManager.wireGuardConfig.collectAsState()
    val exitIp by vpnManager.exitIp.collectAsState()
    val checkingIp by vpnManager.checkingIp.collectAsState()

    val effectiveState = vpnManager.computeEffectiveState(settings)
    val statusText = when (effectiveState) {
        EffectiveVpnState.SYSTEM_VPN_ACTIVE -> stringResource(R.string.vpn_state_system)
        EffectiveVpnState.ORBOT_ACTIVE -> stringResource(R.string.vpn_state_orbot_active)
        EffectiveVpnState.ORBOT_WAITING -> stringResource(R.string.vpn_state_orbot_waiting)
        EffectiveVpnState.WIREGUARD_READY_HANDOFF -> stringResource(R.string.vpn_state_wireguard)
        EffectiveVpnState.PROXY_ACTIVE -> stringResource(R.string.vpn_state_proxy)
        EffectiveVpnState.OFF_DIRECT -> stringResource(R.string.vpn_state_off)
    }

    val orbotInstalled = remember { vpnManager.isPackageInstalled(VpnPrivacyManager.PKG_ORBOT) }
    val protonInstalled = remember { vpnManager.isPackageInstalled(VpnPrivacyManager.PKG_PROTON_VPN) }
    val mozillaInstalled = remember { vpnManager.isPackageInstalled(VpnPrivacyManager.PKG_MOZILLA_VPN) }
    val wgAppInstalled = remember { vpnManager.isPackageInstalled(VpnPrivacyManager.PKG_WIREGUARD) }

    val host = remember(activeUrl) {
        runCatching { URI(activeUrl).host.orEmpty() }.getOrDefault("")
    }

    var proxyHostInput by remember(settings.proxyHost) { mutableStateOf(settings.proxyHost) }
    var proxyPortInput by remember(settings.proxyPort) {
        mutableStateOf(if (settings.proxyPort > 0) settings.proxyPort.toString() else "")
    }
    var proxyUserInput by remember(settings.proxyUsername) { mutableStateOf(settings.proxyUsername) }
    var proxyPassInput by remember { mutableStateOf(vpnManager.getProxyPassword()) }

    var wgPriv by remember(wgConfig) { mutableStateOf(wgConfig.privateKey) }
    var wgAddr by remember(wgConfig) { mutableStateOf(wgConfig.address) }
    var wgDns by remember(wgConfig) { mutableStateOf(wgConfig.dns) }
    var wgPub by remember(wgConfig) { mutableStateOf(wgConfig.peerPublicKey) }
    var wgPsk by remember(wgConfig) { mutableStateOf(wgConfig.presharedKey) }
    var wgEndpoint by remember(wgConfig) { mutableStateOf(wgConfig.endpoint) }

    LaunchedEffect(Unit) {
        vpnManager.probeOrbotPort()
    }

    SafeModalSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Shield, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.vpn_title), style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.close))
                }
            }

            // Live status card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (effectiveState == EffectiveVpnState.OFF_DIRECT) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(12.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(statusText, fontWeight = FontWeight.Bold)
                        Text(
                            if (systemVpn) stringResource(R.string.vpn_system_detected_note)
                            else stringResource(R.string.vpn_honest_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.vpnEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings {
                                it.copy(
                                    vpnEnabled = enabled,
                                    vpnMode = if (enabled && it.vpnMode == VpnMode.OFF) VpnMode.FREE_ORBOT_DOH else it.vpnMode
                                )
                            }
                            if (enabled) scope.launch { vpnManager.probeOrbotPort() }
                        }
                    )
                }
            }

            // 4 Mode Selector
            Text(stringResource(R.string.vpn_routing_mode), style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = settings.vpnMode == VpnMode.OFF || !settings.vpnEnabled,
                    onClick = { onUpdateSettings { it.copy(vpnEnabled = false, vpnMode = VpnMode.OFF) } },
                    label = { Text(stringResource(R.string.vpn_mode_off)) }
                )
                FilterChip(
                    selected = settings.vpnEnabled && settings.vpnMode == VpnMode.FREE_ORBOT_DOH,
                    onClick = {
                        onUpdateSettings {
                            it.copy(vpnEnabled = true, vpnMode = VpnMode.FREE_ORBOT_DOH, dohMode = DoHMode.MAX)
                        }
                        scope.launch { vpnManager.probeOrbotPort() }
                    },
                    label = { Text(stringResource(R.string.vpn_mode_free_orbot)) }
                )
                FilterChip(
                    selected = settings.vpnEnabled && settings.vpnMode == VpnMode.WIREGUARD_CONF,
                    onClick = { onUpdateSettings { it.copy(vpnEnabled = true, vpnMode = VpnMode.WIREGUARD_CONF) } },
                    label = { Text(stringResource(R.string.vpn_mode_wireguard)) }
                )
                FilterChip(
                    selected = settings.vpnEnabled && settings.vpnMode == VpnMode.BYO_PROXY,
                    onClick = { onUpdateSettings { it.copy(vpnEnabled = true, vpnMode = VpnMode.BYO_PROXY) } },
                    label = { Text(stringResource(R.string.vpn_mode_proxy)) }
                )
            }

            // Mode Details
            when {
                settings.vpnEnabled && settings.vpnMode == VpnMode.FREE_ORBOT_DOH -> {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.vpn_free_card_title), fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.vpn_free_card_desc), style = MaterialTheme.typography.labelMedium)
                            Text(
                                if (orbotListening) "SOCKS5 127.0.0.1:9050 ✓ (Remote DNS)"
                                else if (orbotInstalled) stringResource(R.string.vpn_orbot_not_running)
                                else stringResource(R.string.vpn_orbot_not_installed),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (orbotListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (orbotInstalled) {
                                    Button(onClick = { vpnManager.launchApp(VpnPrivacyManager.PKG_ORBOT) }) {
                                        Text(stringResource(R.string.vpn_open_orbot))
                                    }
                                } else {
                                    Button(onClick = { onDismiss(); onOpenUrl(VpnPrivacyManager.URL_ORBOT_FDROID) }) {
                                        Text("Orbot (F-Droid)")
                                    }
                                }
                                OutlinedButton(onClick = {
                                    if (protonInstalled) vpnManager.launchApp(VpnPrivacyManager.PKG_PROTON_VPN)
                                    else { onDismiss(); onOpenUrl(VpnPrivacyManager.URL_PROTON_VPN) }
                                }) {
                                    Text(if (protonInstalled) "Open Proton VPN" else "Proton VPN Free")
                                }
                                TextButton(onClick = { scope.launch { vpnManager.probeOrbotPort() } }) {
                                    Text(stringResource(R.string.reload))
                                }
                            }
                        }
                    }
                }

                settings.vpnEnabled && settings.vpnMode == VpnMode.WIREGUARD_CONF -> {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.VpnKey, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.vpn_wg_title), fontWeight = FontWeight.SemiBold)
                            }
                            Text(stringResource(R.string.vpn_wg_handoff_note), style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VpnProviderPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = settings.vpnPreset == preset,
                                        onClick = { onUpdateSettings { it.copy(vpnPreset = preset) } },
                                        label = { Text(preset.label) }
                                    )
                                }
                            }
                            if (settings.vpnPreset == VpnProviderPreset.MOZILLA) {
                                Text(stringResource(R.string.vpn_mozilla_honest_note), style = MaterialTheme.typography.labelMedium)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onPickWireGuardConf) {
                                    Icon(Icons.Outlined.FileOpen, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.vpn_import_conf))
                                }
                                if (wgConfig.isComplete) {
                                    Button(onClick = { onShareWireGuardConf(wgConfig) }) {
                                        Icon(Icons.Outlined.OpenInNew, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.vpn_handoff_wireguard))
                                    }
                                }
                            }
                            OutlinedTextField(value = wgPriv, onValueChange = { wgPriv = it }, label = { Text("PrivateKey (32-byte base64)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = wgAddr, onValueChange = { wgAddr = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = wgDns, onValueChange = { wgDns = it }, label = { Text("DNS") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            OutlinedTextField(value = wgPub, onValueChange = { wgPub = it }, label = { Text("Peer PublicKey") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = wgPsk, onValueChange = { wgPsk = it }, label = { Text("PresharedKey (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = wgEndpoint, onValueChange = { wgEndpoint = it }, label = { Text("Endpoint (host:port)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    val raw = vpnManager.buildWireGuardConfText(wgPriv, wgAddr, wgDns, wgPub, wgPsk, wgEndpoint, "0.0.0.0/0, ::/0")
                                    vpnManager.parseWireGuardConf(raw).onSuccess { parsed ->
                                        vpnManager.saveWireGuardConfig(parsed)
                                        onToast("WireGuard config validated & saved")
                                    }.onFailure { err ->
                                        onToast("Invalid WireGuard config: ${err.message}")
                                    }
                                }) {
                                    Text(stringResource(R.string.save))
                                }
                                if (wgAppInstalled) {
                                    OutlinedButton(onClick = { vpnManager.launchApp(VpnPrivacyManager.PKG_WIREGUARD) }) {
                                        Text("Open WireGuard")
                                    }
                                } else {
                                    OutlinedButton(onClick = { onDismiss(); onOpenUrl(VpnPrivacyManager.URL_WIREGUARD_APP) }) {
                                        Text("Get WireGuard")
                                    }
                                }
                                if (mozillaInstalled) {
                                    TextButton(onClick = { vpnManager.launchApp(VpnPrivacyManager.PKG_MOZILLA_VPN) }) {
                                        Text("Open Mozilla VPN")
                                    }
                                }
                            }
                        }
                    }
                }

                settings.vpnEnabled && settings.vpnMode == VpnMode.BYO_PROXY -> {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.vpn_proxy_title), fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ProxyProtocol.entries.forEach { proto ->
                                    FilterChip(
                                        selected = settings.proxyProtocol == proto,
                                        onClick = { onUpdateSettings { it.copy(proxyProtocol = proto) } },
                                        label = { Text(proto.label) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = proxyHostInput, onValueChange = { proxyHostInput = it }, label = { Text("Host") }, singleLine = true, modifier = Modifier.weight(2f))
                                OutlinedTextField(value = proxyPortInput, onValueChange = { proxyPortInput = it }, label = { Text("Port") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = proxyUserInput, onValueChange = { proxyUserInput = it }, label = { Text("User (optional)") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = proxyPassInput, onValueChange = { proxyPassInput = it }, label = { Text("Pass (optional)") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Remote DNS (prevent leaks)", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = settings.proxyDns, onCheckedChange = { v -> onUpdateSettings { it.copy(proxyDns = v) } })
                            }
                            Button(onClick = {
                                val p = proxyPortInput.toIntOrNull() ?: 0
                                if (proxyHostInput.isBlank() || p !in 1..65535) {
                                    onToast("Enter a valid proxy host and port (1–65535)")
                                } else {
                                    vpnManager.setProxyPassword(proxyPassInput)
                                    onUpdateSettings {
                                        it.copy(
                                            proxyHost = proxyHostInput.trim(),
                                            proxyPort = p,
                                            proxyUsername = proxyUserInput.trim()
                                        )
                                    }
                                    onToast("Proxy routing saved")
                                }
                            }) { Text(stringResource(R.string.save)) }
                        }
                    }
                }
            }

            // Per-site rule
            if (host.isNotBlank()) {
                HorizontalDivider()
                Text("${stringResource(R.string.vpn_site_rule)}: $host", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = activeSiteRule == SiteVpnRule.FOLLOW_GLOBAL, onClick = { onSetSiteRule(host, SiteVpnRule.FOLLOW_GLOBAL) }, label = { Text("Global") })
                    FilterChip(selected = activeSiteRule == SiteVpnRule.ALWAYS_ON, onClick = { onSetSiteRule(host, SiteVpnRule.ALWAYS_ON) }, label = { Text("Always On") })
                    FilterChip(selected = activeSiteRule == SiteVpnRule.BYPASS, onClick = { onSetSiteRule(host, SiteVpnRule.BYPASS) }, label = { Text("Bypass") })
                }
            }

            // DoH / TRR settings
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Security, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.doh_mode), style = MaterialTheme.typography.titleMedium)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = settings.dohMode == DoHMode.OFF, onClick = { onUpdateSettings { it.copy(dohMode = DoHMode.OFF) } }, label = { Text(stringResource(R.string.doh_off)) })
                FilterChip(selected = settings.dohMode == DoHMode.INCREASED, onClick = { onUpdateSettings { it.copy(dohMode = DoHMode.INCREASED) } }, label = { Text(stringResource(R.string.doh_increased)) })
                FilterChip(selected = settings.dohMode == DoHMode.MAX, onClick = { onUpdateSettings { it.copy(dohMode = DoHMode.MAX) } }, label = { Text(stringResource(R.string.doh_max)) })
            }
            if (settings.dohMode != DoHMode.OFF) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DoHPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.dohPreset == preset,
                            onClick = {
                                onUpdateSettings {
                                    it.copy(
                                        dohPreset = preset,
                                        dohUri = if (preset == DoHPreset.CUSTOM) it.dohUri else preset.uri
                                    )
                                }
                            },
                            label = { Text(preset.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = settings.dohUri,
                    onValueChange = { u -> onUpdateSettings { it.copy(dohPreset = DoHPreset.CUSTOM, dohUri = u) } },
                    label = { Text(stringResource(R.string.doh_uri_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Live Exit IP Verification
            HorizontalDivider()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Public, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.vpn_verify_ip), style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(
                    enabled = !checkingIp,
                    onClick = {
                        scope.launch {
                            vpnManager.verifyExitIp(settings)
                                .onFailure { err -> onToast("IP check failed: ${err.message}") }
                        }
                    }
                ) {
                    if (checkingIp) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text(stringResource(R.string.vpn_check_now))
                    }
                }
            }
            exitIp?.let { info ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("IP: ${info.ip}", fontWeight = FontWeight.Bold)
                        if (info.country.isNotBlank()) Text("Country: ${info.country}", style = MaterialTheme.typography.bodyMedium)
                        if (info.isp.isNotBlank()) Text("ISP / Org: ${info.isp}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
