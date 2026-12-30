/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.vpn

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.util.Base64
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserSettings
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ProxyProtocol
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.SiteVpnRule
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.VpnMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.net.URL

data class WireGuardConfig(
    val privateKey: String = "",
    val address: String = "10.0.0.2/32",
    val dns: String = "1.1.1.1",
    val peerPublicKey: String = "",
    val presharedKey: String = "",
    val endpoint: String = "",
    val allowedIps: String = "0.0.0.0/0, ::/0",
    val rawConf: String = ""
) {
    val isComplete: Boolean
        get() = privateKey.isNotBlank() && peerPublicKey.isNotBlank() && endpoint.contains(":")
}

data class ExitIpInfo(
    val ip: String,
    val country: String = "",
    val isp: String = "",
    val isTor: Boolean = false
)

enum class EffectiveVpnState {
    OFF_DIRECT,
    ORBOT_ACTIVE,
    ORBOT_WAITING,
    WIREGUARD_READY_HANDOFF,
    PROXY_ACTIVE,
    SYSTEM_VPN_ACTIVE
}

class VpnPrivacyManager(private val context: Context) {

    // Note: App-private MODE_PRIVATE prefs (never logged or exported in backups).
    private val secretPrefs: SharedPreferences =
        context.getSharedPreferences("agni_vpn_private_store", Context.MODE_PRIVATE)

    private val _systemVpnActive = MutableStateFlow(checkSystemVpnActive())
    val systemVpnActive: StateFlow<Boolean> = _systemVpnActive.asStateFlow()

    private val _orbotListening = MutableStateFlow(false)
    val orbotListening: StateFlow<Boolean> = _orbotListening.asStateFlow()

    private val _wireGuardConfig = MutableStateFlow(loadWireGuardConfig())
    val wireGuardConfig: StateFlow<WireGuardConfig> = _wireGuardConfig.asStateFlow()

    private val _exitIp = MutableStateFlow<ExitIpInfo?>(null)
    val exitIp: StateFlow<ExitIpInfo?> = _exitIp.asStateFlow()

    private val _checkingIp = MutableStateFlow(false)
    val checkingIp: StateFlow<Boolean> = _checkingIp.asStateFlow()

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    init {
        registerSystemVpnMonitor()
    }

    private fun registerSystemVpnMonitor() {
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val req = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build()
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _systemVpnActive.value = true
                }

                override fun onLost(network: Network) {
                    _systemVpnActive.value = checkSystemVpnActive()
                }
            }
            cm.registerNetworkCallback(req, cb)
            networkCallback = cb
        }
    }

    fun unregister() {
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            networkCallback?.let { cm?.unregisterNetworkCallback(it) }
            networkCallback = null
        }
    }

    private fun checkSystemVpnActive(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.allNetworks
        active.any { net ->
            cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }
    }.getOrDefault(false)

    fun isPackageInstalled(pkg: String): Boolean = runCatching {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    }.getOrDefault(false)

    fun launchApp(pkg: String): Boolean = runCatching {
        val launch = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        true
    }.getOrDefault(false)

    suspend fun probeOrbotPort(): Boolean = withContext(Dispatchers.IO) {
        val ok = runCatching {
            Socket().use { sock ->
                sock.connect(InetSocketAddress("127.0.0.1", ORBOT_SOCKS_PORT), 650)
                true
            }
        }.getOrDefault(false)
        _orbotListening.value = ok
        ok
    }

    fun getProxyPassword(): String = secretPrefs.getString("proxy_password", "").orEmpty()

    fun setProxyPassword(password: String) {
        secretPrefs.edit().putString("proxy_password", password).apply()
    }

    fun saveWireGuardConfig(cfg: WireGuardConfig) {
        _wireGuardConfig.value = cfg
        secretPrefs.edit()
            .putString("wg_private_key", cfg.privateKey.trim())
            .putString("wg_address", cfg.address.trim())
            .putString("wg_dns", cfg.dns.trim())
            .putString("wg_peer_pub", cfg.peerPublicKey.trim())
            .putString("wg_psk", cfg.presharedKey.trim())
            .putString("wg_endpoint", cfg.endpoint.trim())
            .putString("wg_allowed_ips", cfg.allowedIps.trim())
            .putString("wg_raw_conf", cfg.rawConf)
            .apply()
    }

    fun clearWireGuardConfig() {
        _wireGuardConfig.value = WireGuardConfig()
        secretPrefs.edit()
            .remove("wg_private_key")
            .remove("wg_address")
            .remove("wg_dns")
            .remove("wg_peer_pub")
            .remove("wg_psk")
            .remove("wg_endpoint")
            .remove("wg_allowed_ips")
            .remove("wg_raw_conf")
            .apply()
    }

    private fun loadWireGuardConfig(): WireGuardConfig = WireGuardConfig(
        privateKey = secretPrefs.getString("wg_private_key", "").orEmpty(),
        address = secretPrefs.getString("wg_address", "10.0.0.2/32").orEmpty(),
        dns = secretPrefs.getString("wg_dns", "1.1.1.1").orEmpty(),
        peerPublicKey = secretPrefs.getString("wg_peer_pub", "").orEmpty(),
        presharedKey = secretPrefs.getString("wg_psk", "").orEmpty(),
        endpoint = secretPrefs.getString("wg_endpoint", "").orEmpty(),
        allowedIps = secretPrefs.getString("wg_allowed_ips", "0.0.0.0/0, ::/0").orEmpty(),
        rawConf = secretPrefs.getString("wg_raw_conf", "").orEmpty()
    )

    fun parseWireGuardConf(rawText: String): Result<WireGuardConfig> = runCatching {
        var section = ""
        var privateKey = ""
        var address = "10.0.0.2/32"
        var dns = "1.1.1.1"
        var publicKey = ""
        var psk = ""
        var endpoint = ""
        var allowedIps = "0.0.0.0/0, ::/0"

        rawText.lineSequence().forEach { rawLine ->
            val line = rawLine.substringBefore('#').trim()
            if (line.isBlank()) return@forEach
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.lowercase()
                return@forEach
            }
            val eq = line.indexOf('=')
            if (eq <= 0) return@forEach
            val key = line.substring(0, eq).trim().lowercase()
            val value = line.substring(eq + 1).trim()
            when (section) {
                "[interface]" -> when (key) {
                    "privatekey" -> privateKey = value
                    "address" -> address = value
                    "dns" -> dns = value
                }
                "[peer]" -> when (key) {
                    "publickey" -> publicKey = value
                    "presharedkey" -> psk = value
                    "endpoint" -> endpoint = value
                    "allowedips" -> allowedIps = value
                }
            }
        }

        if (privateKey.isBlank()) error("Missing [Interface] PrivateKey")
        if (publicKey.isBlank()) error("Missing [Peer] PublicKey")
        if (!endpoint.contains(":")) error("Missing or invalid [Peer] Endpoint (host:port)")
        validateBase64Key(privateKey, "PrivateKey")
        validateBase64Key(publicKey, "PublicKey")
        if (psk.isNotBlank()) validateBase64Key(psk, "PresharedKey")

        WireGuardConfig(
            privateKey = privateKey,
            address = address,
            dns = dns,
            peerPublicKey = publicKey,
            presharedKey = psk,
            endpoint = endpoint,
            allowedIps = allowedIps,
            rawConf = buildWireGuardConfText(privateKey, address, dns, publicKey, psk, endpoint, allowedIps)
        )
    }

    private fun validateBase64Key(value: String, label: String) {
        val decoded = runCatching { Base64.decode(value, Base64.DEFAULT) }.getOrNull()
            ?: error("Invalid base64 in $label")
        if (decoded.size != 32) error("$label must decode to 32 bytes (got ${decoded.size})")
    }

    fun buildWireGuardConfText(
        privateKey: String,
        address: String,
        dns: String,
        peerPublicKey: String,
        presharedKey: String,
        endpoint: String,
        allowedIps: String
    ): String = buildString {
        appendLine("[Interface]")
        appendLine("PrivateKey = ${privateKey.trim()}")
        if (address.isNotBlank()) appendLine("Address = ${address.trim()}")
        if (dns.isNotBlank()) appendLine("DNS = ${dns.trim()}")
        appendLine()
        appendLine("[Peer]")
        appendLine("PublicKey = ${peerPublicKey.trim()}")
        if (presharedKey.isNotBlank()) appendLine("PresharedKey = ${presharedKey.trim()}")
        if (endpoint.isNotBlank()) appendLine("Endpoint = ${endpoint.trim()}")
        appendLine("AllowedIPs = ${allowedIps.trim().ifBlank { "0.0.0.0/0, ::/0" }}")
    }

    fun exportWireGuardHandoffFile(cfg: WireGuardConfig): File? = runCatching {
        val dir = File(context.cacheDir, "extensions").apply { mkdirs() }
        val file = File(dir, "agni-wireguard.conf")
        val text = cfg.rawConf.ifBlank {
            buildWireGuardConfText(
                cfg.privateKey, cfg.address, cfg.dns,
                cfg.peerPublicKey, cfg.presharedKey, cfg.endpoint, cfg.allowedIps
            )
        }
        file.writeText(text, Charsets.UTF_8)
        file
    }.getOrNull()

    fun computeEffectiveState(settings: BrowserSettings): EffectiveVpnState {
        if (_systemVpnActive.value) return EffectiveVpnState.SYSTEM_VPN_ACTIVE
        if (!settings.vpnEnabled || settings.vpnMode == VpnMode.OFF) return EffectiveVpnState.OFF_DIRECT
        return when (settings.vpnMode) {
            VpnMode.OFF -> EffectiveVpnState.OFF_DIRECT
            VpnMode.FREE_ORBOT_DOH -> {
                if (_orbotListening.value) EffectiveVpnState.ORBOT_ACTIVE
                else EffectiveVpnState.ORBOT_WAITING
            }
            VpnMode.WIREGUARD_CONF -> EffectiveVpnState.WIREGUARD_READY_HANDOFF
            VpnMode.BYO_PROXY -> {
                if (settings.proxyHost.isNotBlank() && settings.proxyPort in 1..65535) {
                    EffectiveVpnState.PROXY_ACTIVE
                } else EffectiveVpnState.OFF_DIRECT
            }
        }
    }

    fun buildExtensionProxyPayload(
        settings: BrowserSettings,
        siteRules: Map<String, SiteVpnRule>
    ): JSONObject {
        val rulesJson = JSONObject()
        siteRules.forEach { (host, rule) -> rulesJson.put(host, rule.id) }

        val active = settings.vpnEnabled && settings.vpnMode != VpnMode.OFF
        return when (settings.vpnMode) {
            VpnMode.FREE_ORBOT_DOH -> JSONObject()
                .put("enabled", active && _orbotListening.value)
                .put("type", "socks")
                .put("host", "127.0.0.1")
                .put("port", ORBOT_SOCKS_PORT)
                .put("proxyDns", true)
                .put("siteRules", rulesJson)
            VpnMode.BYO_PROXY -> JSONObject()
                .put("enabled", active && settings.proxyHost.isNotBlank() && settings.proxyPort in 1..65535)
                .put("type", settings.proxyProtocol.id)
                .put("host", settings.proxyHost.trim())
                .put("port", settings.proxyPort)
                .put("username", settings.proxyUsername.trim())
                .put("password", getProxyPassword())
                .put("proxyDns", settings.proxyDns)
                .put("siteRules", rulesJson)
            else -> JSONObject()
                .put("enabled", false)
                .put("type", "socks")
                .put("host", "")
                .put("port", 0)
                .put("proxyDns", true)
                .put("siteRules", rulesJson)
        }
    }

    suspend fun verifyExitIp(settings: BrowserSettings): Result<ExitIpInfo> = withContext(Dispatchers.IO) {
        _checkingIp.value = true
        try {
            val proxy: Proxy = when {
                settings.vpnEnabled && settings.vpnMode == VpnMode.FREE_ORBOT_DOH && _orbotListening.value ->
                    Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", ORBOT_SOCKS_PORT))
                settings.vpnEnabled && settings.vpnMode == VpnMode.BYO_PROXY &&
                    settings.proxyHost.isNotBlank() && settings.proxyPort in 1..65535 -> {
                    val pType = when (settings.proxyProtocol) {
                        ProxyProtocol.SOCKS5, ProxyProtocol.SOCKS4 -> Proxy.Type.SOCKS
                        ProxyProtocol.HTTP, ProxyProtocol.HTTPS -> Proxy.Type.HTTP
                    }
                    Proxy(pType, InetSocketAddress(settings.proxyHost.trim(), settings.proxyPort))
                }
                else -> Proxy.NO_PROXY
            }

            // Primary: Mullvad JSON API; fallbacks: ipwho.is, api.ipify.org
            val result = fetchMullvadJson(proxy)
                ?: fetchIpWhoJson(proxy)
                ?: fetchIpifyJson(proxy)
                ?: error("Could not reach exit IP verification endpoints")

            _exitIp.value = result
            Result.success(result)
        } catch (e: Throwable) {
            Result.failure(e)
        } finally {
            _checkingIp.value = false
        }
    }

    private fun fetchMullvadJson(proxy: Proxy): ExitIpInfo? = runCatching {
        val body = httpGet("https://am.i.mullvad.net/json", proxy)
        val o = JSONObject(body)
        ExitIpInfo(
            ip = o.optString("ip").takeIf { it.isNotBlank() } ?: return null,
            country = o.optString("country").orEmpty(),
            isp = o.optString("organization").orEmpty(),
            isTor = o.optBoolean("mullvad_exit_ip", false)
        )
    }.getOrNull()

    private fun fetchIpWhoJson(proxy: Proxy): ExitIpInfo? = runCatching {
        val body = httpGet("https://ipwho.is/", proxy)
        val o = JSONObject(body)
        ExitIpInfo(
            ip = o.optString("ip").takeIf { it.isNotBlank() } ?: return null,
            country = o.optString("country").orEmpty(),
            isp = o.optJSONObject("connection")?.optString("isp").orEmpty()
        )
    }.getOrNull()

    private fun fetchIpifyJson(proxy: Proxy): ExitIpInfo? = runCatching {
        val body = httpGet("https://api.ipify.org?format=json", proxy)
        val o = JSONObject(body)
        ExitIpInfo(ip = o.optString("ip").takeIf { it.isNotBlank() } ?: return null)
    }.getOrNull()

    private fun httpGet(urlStr: String, proxy: Proxy): String {
        val conn = (URL(urlStr).openConnection(proxy) as HttpURLConnection).apply {
            connectTimeout = 9_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "ShriradhakrishnaAnveshakaAgni")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    companion object {
        const val PKG_ORBOT = "org.torproject.android"
        const val PKG_PROTON_VPN = "ch.protonvpn.android"
        const val PKG_MOZILLA_VPN = "org.mozilla.firefox.vpn"
        const val PKG_WIREGUARD = "com.wireguard.android"
        const val ORBOT_SOCKS_PORT = 9050
        const val URL_ORBOT_FDROID = "https://f-droid.org/packages/org.torproject.android/"
        const val URL_PROTON_VPN = "https://protonvpn.com/free-vpn"
        const val URL_WIREGUARD_APP = "https://www.wireguard.com/install/"
    }
}
