/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni

import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserSettings
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserTabState
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.DeveloperGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeveloperGateTest {

    @Test
    fun defaults_areStrictlyOff() {
        val defaults = BrowserSettings()
        assertFalse(defaults.developerModeEnabled)
        assertFalse(defaults.allowInternalUrls)
        assertFalse(defaults.allowLocalXpiInstall)
        assertFalse(defaults.devtoolsMenuEnabled)
        assertFalse(defaults.remoteDebuggingEnabled)
        assertFalse(DeveloperGate.canShowDevToolsMenu(defaults))
        assertFalse(DeveloperGate.canEnableRemoteDebugging(defaults))
        assertFalse(DeveloperGate.canInstallLocalXpi(defaults))
    }

    @Test
    fun internalUrls_blockedByDefault_andAllowedWhenBothFlagsOn() {
        val defaults = BrowserSettings()
        assertFalse(DeveloperGate.canAccessInternalUrl(defaults, "agni://config"))
        assertFalse(DeveloperGate.canAccessInternalUrl(defaults, "agni://version"))
        assertFalse(DeveloperGate.canAccessInternalUrl(defaults, "about:config"))
        assertFalse(DeveloperGate.canAccessInternalUrl(defaults, "about:support"))
        assertTrue(DeveloperGate.canAccessInternalUrl(defaults, BrowserTabState.ABOUT_HOME))
        assertTrue(DeveloperGate.canAccessInternalUrl(defaults, "https://shriradhakrishnasharnam-informatics.github.io/"))

        val masterOnly = defaults.copy(developerModeEnabled = true)
        assertFalse(DeveloperGate.canAccessInternalUrl(masterOnly, "agni://config"))
        assertFalse(DeveloperGate.canShowDevToolsMenu(masterOnly))
        assertFalse(DeveloperGate.canInstallLocalXpi(masterOnly))

        val xpiWithoutMaster = defaults.copy(developerModeEnabled = false, allowLocalXpiInstall = true)
        assertFalse(DeveloperGate.canInstallLocalXpi(xpiWithoutMaster))

        val fullyOn = defaults.copy(
            developerModeEnabled = true,
            allowInternalUrls = true,
            allowLocalXpiInstall = true,
            devtoolsMenuEnabled = true,
            remoteDebuggingEnabled = true
        )
        assertTrue(DeveloperGate.canAccessInternalUrl(fullyOn, "agni://config"))
        assertTrue(DeveloperGate.canAccessInternalUrl(fullyOn, "about:support"))
        assertTrue(DeveloperGate.canShowDevToolsMenu(fullyOn))
        assertTrue(DeveloperGate.canEnableRemoteDebugging(fullyOn))
        assertTrue(DeveloperGate.canInstallLocalXpi(fullyOn))
        assertEquals("config", DeveloperGate.canonicalInternalRoute("about:config"))
        assertEquals("flags", DeveloperGate.canonicalInternalRoute("agni://flags?tab=all"))
    }
}
