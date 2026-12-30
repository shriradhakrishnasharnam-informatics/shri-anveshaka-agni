/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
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
import androidx.compose.runtime.getValue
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
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.security.SiteSecurityInfo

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
    val host = securityInfo?.host?.takeIf { it.isNotBlank() }
        ?: runCatching { java.net.URI(url).host.orEmpty() }.getOrDefault(url)
    val isSecure = securityInfo?.isSecure ?: url.startsWith("https://", ignoreCase = true)
    val cert = securityInfo?.certificate
    var certExpanded by remember { mutableStateOf(false) }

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

                    // Expandable X.509 Certificate Details
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { certExpanded = !certExpanded }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.Security, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(stringResource(R.string.certificate_details), fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = when {
                                                cert != null -> "Issued by ${cert.issuerOrg.ifBlank { cert.issuerCommonName }}"
                                                isSecure -> securityInfo?.securityModeLabel ?: "HTTPS / TLS encrypted"
                                                else -> stringResource(R.string.certificate_unavailable)
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(
                                    if (certExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null
                                )
                            }

                            AnimatedVisibility(visible = certExpanded) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 12.dp)
                                ) {
                                    if (cert == null) {
                                        Text(
                                            text = if (isSecure) {
                                                "TLS session active (${securityInfo?.securityModeLabel ?: "verified"}), but the server X.509 certificate object was not exposed by this load."
                                            } else {
                                                "No SSL/TLS certificate — connection is unencrypted."
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        CertFieldRow("Subject CN", cert.subjectCommonName)
                                        if (cert.subjectOrg.isNotBlank()) CertFieldRow("Organization (O)", cert.subjectOrg)
                                        if (cert.subjectOrgUnit.isNotBlank()) CertFieldRow("Unit (OU)", cert.subjectOrgUnit)
                                        if (cert.subjectAltNames.isNotEmpty()) {
                                            CertFieldRow("SANs", cert.subjectAltNames.take(12).joinToString(", "))
                                        }
                                        HorizontalDivider()
                                        CertFieldRow("Issuer CN", cert.issuerCommonName)
                                        if (cert.issuerOrg.isNotBlank()) CertFieldRow("Issuer O", cert.issuerOrg)
                                        HorizontalDivider()
                                        CertFieldRow("Valid From", cert.validFromFormatted)
                                        CertFieldRow(
                                            "Valid Until",
                                            "${cert.validUntilFormatted} (${if (cert.isExpired) "EXPIRED" else "${cert.daysRemaining}d left"})"
                                        )
                                        CertFieldRow("Serial Number", cert.serialHex, mono = true)
                                        CertFieldRow("Signature Algo", cert.signatureAlgorithm)
                                        CertFieldRow(
                                            "Public Key",
                                            if (cert.publicKeyBits > 0) "${cert.publicKeyAlgorithm} (${cert.publicKeyBits}-bit)"
                                            else cert.publicKeyAlgorithm
                                        )
                                        if (cert.sha256Fingerprint.isNotBlank()) {
                                            CopyableFingerprintRow("SHA-256", cert.sha256Fingerprint, onCopyText)
                                        }
                                        if (cert.sha1Fingerprint.isNotBlank()) {
                                            CopyableFingerprintRow("SHA-1", cert.sha1Fingerprint, onCopyText)
                                        }
                                    }
                                }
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

@Composable
private fun CertFieldRow(label: String, value: String, mono: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            fontSize = 12.sp,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CopyableFingerprintRow(label: String, value: String, onCopy: (String) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(onClick = { onCopy(value) }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy $label", modifier = Modifier.size(16.dp))
        }
    }
}
