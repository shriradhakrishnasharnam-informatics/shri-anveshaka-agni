/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.security

import java.net.InetSocketAddress
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.security.interfaces.DSAPublicKey
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLParameters
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class ParsedCertificate(
    val subjectCommonName: String,
    val subjectOrg: String,
    val subjectOrgUnit: String,
    val subjectAltNames: List<String>,
    val issuerCommonName: String,
    val issuerOrg: String,
    val validFromFormatted: String,
    val validUntilFormatted: String,
    val validFromDisplay: String,
    val validUntilDisplay: String,
    val daysRemaining: Long,
    val isExpired: Boolean,
    val serialHex: String,
    val signatureAlgorithm: String,
    val publicKeyAlgorithm: String,
    val publicKeyBits: Int,
    val sha256Fingerprint: String,
    val sha256FingerprintSpaced: String,
    val publicKeySha256Fingerprint: String,
    val sha1Fingerprint: String
)

data class SiteSecurityInfo(
    val isSecure: Boolean,
    val securityModeLabel: String,
    val origin: String,
    val host: String,
    val certificate: ParsedCertificate? = null,
    val certificateChain: List<ParsedCertificate> = emptyList()
)

object CertificateParser {

    fun parse(cert: X509Certificate?, nowMillis: Long = System.currentTimeMillis()): ParsedCertificate? {
        if (cert == null) return null
        val subjectDn = cert.subjectX500Principal?.name.orEmpty()
        val issuerDn = cert.issuerX500Principal?.name.orEmpty()

        val notBefore = cert.notBefore ?: Date(0L)
        val notAfter = cert.notAfter ?: Date(0L)
        val daysRemaining = TimeUnit.MILLISECONDS.toDays(notAfter.time - nowMillis)
        val isExpired = notAfter.time < nowMillis

        val sans = runCatching {
            cert.subjectAlternativeNames.orEmpty().mapNotNull { entry ->
                if (entry.size >= 2) {
                    val kind = entry[0] as? Int
                    val value = entry[1]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    when (kind) {
                        2 -> value // DNS name
                        7 -> value // IP address
                        else -> null
                    }
                } else null
            }
        }.getOrDefault(emptyList())

        val encoded = runCatching { cert.encoded }.getOrDefault(ByteArray(0))
        val pubKey = cert.publicKey
        val pubKeyEncoded = runCatching { pubKey?.encoded ?: ByteArray(0) }.getOrDefault(ByteArray(0))
        val pubAlgo = pubKey?.algorithm ?: "Unknown"
        val pubBits = when (pubKey) {
            is RSAPublicKey -> pubKey.modulus.bitLength()
            is ECPublicKey -> pubKey.params?.order?.bitLength() ?: 0
            is DSAPublicKey -> pubKey.params?.p?.bitLength() ?: 0
            else -> 0
        }

        val serialHex = runCatching {
            cert.serialNumber.toByteArray().toColonHex()
        }.getOrDefault("")

        val sha256Colon = digestColonHex(encoded, "SHA-256")
        val sha256Spaced = digestSpacedHex(encoded, "SHA-256")
        val pubKeySha256 = digestSpacedHex(pubKeyEncoded, "SHA-256")

        return ParsedCertificate(
            subjectCommonName = extractDnField(subjectDn, "CN").ifBlank { subjectDn },
            subjectOrg = extractDnField(subjectDn, "O"),
            subjectOrgUnit = extractDnField(subjectDn, "OU"),
            subjectAltNames = sans,
            issuerCommonName = extractDnField(issuerDn, "CN").ifBlank { issuerDn },
            issuerOrg = extractDnField(issuerDn, "O"),
            validFromFormatted = formatUtc(notBefore),
            validUntilFormatted = formatUtc(notAfter),
            validFromDisplay = formatDisplayDate(notBefore),
            validUntilDisplay = formatDisplayDate(notAfter),
            daysRemaining = daysRemaining,
            isExpired = isExpired,
            serialHex = serialHex,
            signatureAlgorithm = cert.sigAlgName ?: "Unknown",
            publicKeyAlgorithm = pubAlgo,
            publicKeyBits = pubBits,
            sha256Fingerprint = sha256Colon,
            sha256FingerprintSpaced = sha256Spaced,
            publicKeySha256Fingerprint = pubKeySha256,
            sha1Fingerprint = digestColonHex(encoded, "SHA-1")
        )
    }

    /**
     * Fetches the verified TLS peer certificate chain (leaf -> intermediate -> root)
     * strictly using the platform's default TrustManager (never bypassing verification).
     * Intended to run on Dispatchers.IO only when the user explicitly inspects certificate details.
     */
    fun fetchVerifiedChain(host: String, port: Int = 443, timeoutMs: Int = 4500): List<ParsedCertificate> {
        val cleanHost = host.trim().lowercase(Locale.US)
        if (cleanHost.isBlank() || cleanHost.contains('/') || cleanHost.contains(' ')) return emptyList()
        return runCatching {
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            val socket = (factory.createSocket() as SSLSocket)
            socket.use { ssl ->
                val params = ssl.sslParameters ?: SSLParameters()
                runCatching {
                    if (cleanHost.any { it.isLetter() }) {
                        params.serverNames = listOf(SNIHostName(cleanHost))
                    }
                    params.endpointIdentificationAlgorithm = "HTTPS"
                    ssl.sslParameters = params
                }
                ssl.connect(InetSocketAddress(cleanHost, port), timeoutMs)
                ssl.soTimeout = timeoutMs
                ssl.startHandshake()
                val now = System.currentTimeMillis()
                ssl.session.peerCertificates
                    .filterIsInstance<X509Certificate>()
                    .mapNotNull { parse(it, now) }
            }
        }.getOrDefault(emptyList())
    }

    internal fun extractDnField(dn: String, key: String): String {
        if (dn.isBlank()) return ""
        val target = "${key.uppercase(Locale.US)}="
        val parts = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuote = false
        var escape = false
        for (ch in dn) {
            when {
                escape -> { cur.append(ch); escape = false }
                ch == '\\' -> escape = true
                ch == '"' -> inQuote = !inQuote
                ch == ',' && !inQuote -> { parts.add(cur.toString().trim()); cur.clear() }
                else -> cur.append(ch)
            }
        }
        if (cur.isNotEmpty()) parts.add(cur.toString().trim())
        return parts.firstOrNull { it.uppercase(Locale.US).startsWith(target) }
            ?.substring(target.length)
            ?.trim()
            ?.removeSurrounding("\"")
            .orEmpty()
    }

    internal fun digestColonHex(bytes: ByteArray, algorithm: String): String {
        if (bytes.isEmpty()) return ""
        return runCatching {
            MessageDigest.getInstance(algorithm).digest(bytes).toColonHex()
        }.getOrDefault("")
    }

    internal fun digestSpacedHex(bytes: ByteArray, algorithm: String): String {
        if (bytes.isEmpty()) return ""
        return runCatching {
            MessageDigest.getInstance(algorithm).digest(bytes).toSpacedHex()
        }.getOrDefault("")
    }

    private fun ByteArray.toColonHex(): String =
        joinToString(":") { b -> "%02X".format(b.toInt() and 0xFF) }

    private fun ByteArray.toSpacedHex(): String =
        joinToString(" ") { b -> "%02X".format(b.toInt() and 0xFF) }

    private fun formatUtc(date: Date): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(date)
    }

    private fun formatDisplayDate(date: Date): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(date)
    }
}
