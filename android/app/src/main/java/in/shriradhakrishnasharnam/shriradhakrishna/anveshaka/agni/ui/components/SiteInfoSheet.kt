/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.R
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.security.CertificateParser
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.security.ParsedCertificate
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.security.SiteSecurityInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SiteInfoSheet(
    url: String,
    securityInfo: SiteSecurityInfo?,
    isDesktopMode: Boolean,
    etpEnabled: Boolean,
    onCopyText: (String) -> Unit,
    onClearSiteData: (host: String) -> Unit,
    onToggleEtp: () -> Unit,
    onToggleDesktop: () -> Unit,
    onDismiss: () -> Unit
) {
    val parsedUri = remember(url) { runCatching { java.net.URI(url) }.getOrNull() }
    val host = securityInfo?.host?.takeIf { it.isNotBlank() } ?: parsedUri?.host.orEmpty()
    val port = parsedUri?.port?.takeIf { it > 0 } ?: 443
    val isSecure = securityInfo?.isSecure ?: url.startsWith("https://", ignoreCase = true)

    var showCertViewer by remember { mutableStateOf(isSecure) }
    var chain by remember(url, securityInfo) {
        mutableStateOf(
            when {
                !securityInfo?.certificateChain.isNullOrEmpty() -> securityInfo!!.certificateChain
                securityInfo?.certificate != null -> listOf(securityInfo.certificate)
                else -> emptyList()
            }
        )
    }
    var fetchingChain by remember(url) { mutableStateOf(false) }

    // Fetch the verified full chain (leaf + intermediate + root) strictly when the user taps Lock
    LaunchedEffect(host, port, isSecure) {
        if (isSecure && host.isNotBlank() && url.startsWith("https://", ignoreCase = true)) {
            fetchingChain = true
            val fetched = withContext(Dispatchers.IO) {
                CertificateParser.fetchVerifiedChain(host, port)
            }
            if (fetched.isNotEmpty()) {
                chain = fetched
            }
            fetchingChain = false
        }
    }

    if (showCertViewer && isSecure) {
        CertificateViewerDialog(
            host = host,
            securityModeLabel = securityInfo?.securityModeLabel ?: "Verified TLS",
            chain = chain,
            isLoadingChain = fetchingChain,
            onCopyText = onCopyText,
            onOpenSiteControls = { showCertViewer = false },
            onDismiss = onDismiss
        )
        return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 10.dp,
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp)
                ) {
                    // Header: Hostname + connection status badge
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSecure) Color(0xFF1B5E20).copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.errorContainer
                                )
                        ) {
                            Icon(
                                imageVector = if (isSecure) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                contentDescription = null,
                                tint = if (isSecure) Color(0xFF66BB6A) else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = host.ifBlank { stringResource(R.string.site_info_title) },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isSecure) {
                                    stringResource(R.string.site_connection_secure)
                                } else {
                                    stringResource(R.string.site_connection_not_secure)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSecure) Color(0xFF66BB6A) else MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    HorizontalDivider()

                    if (isSecure) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showCertViewer = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.Security, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(stringResource(R.string.certificate_viewer_title), fontWeight = FontWeight.SemiBold)
                                        val leaf = chain.firstOrNull()
                                        Text(
                                            text = if (leaf != null) {
                                                "Issued by ${leaf.issuerOrg.ifBlank { leaf.issuerCommonName }}"
                                            } else {
                                                securityInfo?.securityModeLabel ?: "HTTPS / TLS encrypted"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                            }
                        }
                    }

                    // Per-site controls
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.Shield, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(stringResource(R.string.tracking_shield_short))
                                }
                                Switch(checked = etpEnabled, onCheckedChange = { onToggleEtp() })
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.DesktopWindows, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(stringResource(R.string.desktop_mode))
                                }
                                Switch(checked = isDesktopMode, onCheckedChange = { onToggleDesktop() })
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            ) {
                                Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.site_permissions_summary),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (host.isNotBlank() && url.startsWith("http", ignoreCase = true)) {
                        OutlinedButton(
                            onClick = { onClearSiteData(host); onDismiss() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.clear_site_data), color = MaterialTheme.colorScheme.error)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.close))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-detail X.509 Certificate Viewer matching reference layout:
 * Chain dropdown selector -> ISSUED TO -> ISSUED BY -> VALIDITY PERIOD ->
 * SHA-256 FINGERPRINTS (Certificate + Public Key) -> EXTENSIONS (full SAN list).
 */
@Composable
fun CertificateViewerDialog(
    host: String,
    securityModeLabel: String,
    chain: List<ParsedCertificate>,
    isLoadingChain: Boolean,
    onCopyText: (String) -> Unit,
    onOpenSiteControls: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedIdx by remember(chain.size) { mutableIntStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    val cert = chain.getOrNull(selectedIdx) ?: chain.firstOrNull()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 22.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    // Header: Title + Close
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.certificate_viewer_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onOpenSiteControls) {
                                Text(stringResource(R.string.site_controls_short))
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Chain selector dropdown (*.domain.com ▾)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = chain.size > 1) { menuOpen = true }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = cert?.subjectCommonName?.ifBlank { host } ?: host,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isLoadingChain && chain.isEmpty()) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    Icons.Outlined.ArrowDropDown,
                                    contentDescription = stringResource(R.string.certificate_chain_select)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            chain.forEachIndexed { idx, c ->
                                val role = when {
                                    idx == 0 -> stringResource(R.string.cert_role_leaf)
                                    idx == chain.lastIndex -> stringResource(R.string.cert_role_root)
                                    else -> stringResource(R.string.cert_role_intermediate)
                                }
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                c.subjectCommonName.ifBlank { c.subjectOrg.ifBlank { "Certificate #${idx + 1}" } },
                                                fontWeight = if (idx == selectedIdx) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                role,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedIdx = idx
                                        menuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 12.dp)
                    ) {
                        if (cert == null) {
                            if (isLoadingChain) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(vertical = 20.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(stringResource(R.string.certificate_loading))
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.certificate_tls_no_object, securityModeLabel),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            // ISSUED TO
                            CertSectionHeader(stringResource(R.string.cert_section_issued_to))
                            CertDetailBlock(
                                label = stringResource(R.string.cert_common_name),
                                value = cert.subjectCommonName.ifBlank { host }
                            )
                            if (cert.subjectOrg.isNotBlank()) {
                                CertDetailBlock(stringResource(R.string.cert_organisation), cert.subjectOrg)
                            }
                            if (cert.subjectOrgUnit.isNotBlank()) {
                                CertDetailBlock(stringResource(R.string.cert_org_unit), cert.subjectOrgUnit)
                            }
                            CertDetailCopyBlock(
                                label = stringResource(R.string.cert_serial_number),
                                value = cert.serialHex.ifBlank { "—" },
                                mono = true,
                                onCopy = onCopyText
                            )

                            // ISSUED BY
                            Spacer(Modifier.height(4.dp))
                            CertSectionHeader(stringResource(R.string.cert_section_issued_by))
                            CertDetailBlock(
                                label = stringResource(R.string.cert_common_name),
                                value = cert.issuerCommonName.ifBlank { "—" }
                            )
                            if (cert.issuerOrg.isNotBlank()) {
                                CertDetailBlock(stringResource(R.string.cert_organisation), cert.issuerOrg)
                            }

                            // VALIDITY PERIOD
                            Spacer(Modifier.height(4.dp))
                            CertSectionHeader(stringResource(R.string.cert_section_validity))
                            CertDetailBlock(
                                label = stringResource(R.string.cert_issued_on),
                                value = cert.validFromDisplay
                            )
                            CertDetailBlock(
                                label = stringResource(R.string.cert_expires_on),
                                value = if (cert.isExpired) "${cert.validUntilDisplay} (Expired)" else cert.validUntilDisplay
                            )

                            // SHA-256 FINGERPRINTS
                            Spacer(Modifier.height(4.dp))
                            CertSectionHeader(stringResource(R.string.cert_section_fingerprints))
                            if (cert.sha256FingerprintSpaced.isNotBlank()) {
                                CertDetailCopyBlock(
                                    label = stringResource(R.string.cert_fp_certificate),
                                    value = cert.sha256FingerprintSpaced,
                                    mono = true,
                                    onCopy = onCopyText
                                )
                            }
                            if (cert.publicKeySha256Fingerprint.isNotBlank()) {
                                CertDetailCopyBlock(
                                    label = stringResource(R.string.cert_fp_public_key),
                                    value = cert.publicKeySha256Fingerprint,
                                    mono = true,
                                    onCopy = onCopyText
                                )
                            }

                            // EXTENSIONS -> Subject Alternative Name (full list, zero truncation!)
                            if (cert.subjectAltNames.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                CertSectionHeader(stringResource(R.string.cert_section_extensions))
                                Text(
                                    text = stringResource(R.string.cert_san_heading),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    cert.subjectAltNames.forEach { san ->
                                        Text(
                                            text = san,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CertSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    )
}

@Composable
private fun CertDetailBlock(label: String, value: String, mono: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
        )
    }
}

@Composable
private fun CertDetailCopyBlock(
    label: String,
    value: String,
    mono: Boolean = false,
    onCopy: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable { onCopy(value) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = value,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
            )
        }
        IconButton(onClick = { onCopy(value) }, modifier = Modifier.size(34.dp)) {
            Icon(
                Icons.Outlined.ContentCopy,
                contentDescription = "Copy $label",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
