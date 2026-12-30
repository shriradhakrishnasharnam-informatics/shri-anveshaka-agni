/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni

import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.security.CertificateParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CertificateParserTest {

    @Test
    fun parseNull_returnsNullSafely() {
        assertNull(CertificateParser.parse(null))
    }

    @Test
    fun extractDnField_handlesQuotedCommasAndCase() {
        val dn = """CN=*.github.io,O="GitHub, Inc.",OU=Platform Security,C=US"""
        assertEquals("*.github.io", CertificateParser.extractDnField(dn, "CN"))
        assertEquals("GitHub, Inc.", CertificateParser.extractDnField(dn, "o"))
        assertEquals("Platform Security", CertificateParser.extractDnField(dn, "OU"))
        assertEquals("", CertificateParser.extractDnField(dn, "L"))
        assertEquals("", CertificateParser.extractDnField("", "CN"))
    }

    @Test
    fun digestColonHex_computesExpectedSha256AndSha1() {
        val empty = CertificateParser.digestColonHex(ByteArray(0), "SHA-256")
        assertEquals("", empty)

        val sha256 = CertificateParser.digestColonHex("abc".toByteArray(Charsets.UTF_8), "SHA-256")
        assertEquals(
            "BA:78:16:BF:8F:01:CF:EA:41:41:40:DE:5D:AE:22:23:B0:03:61:A3:96:17:7A:9C:B4:10:FF:61:F2:00:15:AD",
            sha256
        )

        val sha1 = CertificateParser.digestColonHex("abc".toByteArray(Charsets.UTF_8), "SHA-1")
        assertTrue(sha1.startsWith("A9:99:3E:36:"))
        assertEquals(20 * 3 - 1, sha1.length)

        val sha256Spaced = CertificateParser.digestSpacedHex("abc".toByteArray(Charsets.UTF_8), "SHA-256")
        assertEquals(
            "BA 78 16 BF 8F 01 CF EA 41 41 40 DE 5D AE 22 23 B0 03 61 A3 96 17 7A 9C B4 10 FF 61 F2 00 15 AD",
            sha256Spaced
        )
    }
}
