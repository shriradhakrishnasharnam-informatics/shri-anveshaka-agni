/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni

import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserTabState
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.NavAction
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.NavigationHistoryController
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.TabNavState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabNavigationHistoryTest {

    @Test
    fun siteA_to_siteB_back_and_refresh_staysOnSiteA_withCanGoForwardTrue() {
        var state = TabNavState()
        state = NavigationHistoryController.onNavigateToUrl(state, "https://site-a.example/")
        state = NavigationHistoryController.onSessionHistoryFlags(state, canGoBack = false, canGoForward = false)

        state = NavigationHistoryController.onNavigateToUrl(state, "https://site-b.example/")
        state = NavigationHistoryController.onSessionHistoryFlags(state, canGoBack = true, canGoForward = false)

        val (afterBack, backAction) = NavigationHistoryController.resolveBack(state)
        assertEquals(NavAction.GoBackSession, backAction)

        // GeckoView commits Site A with forward history preserved
        val onA = NavigationHistoryController.onLocationCommitted(
            NavigationHistoryController.onSessionHistoryFlags(afterBack, canGoBack = false, canGoForward = true),
            "https://site-a.example/"
        )
        assertFalse(onA.isShowingHome)
        assertEquals("https://site-a.example/", onA.currentUrl)
        assertTrue(onA.effectiveCanGoForward)
        assertEquals(NavAction.ReloadSession, NavigationHistoryController.resolveRefresh(onA))
    }

    @Test
    fun home_to_siteA_back_showsHome_and_refresh_staysOnHome() {
        var state = TabNavState()
        state = NavigationHistoryController.onNavigateToUrl(state, "https://site-a.example/")
        state = NavigationHistoryController.onSessionHistoryFlags(state, canGoBack = false, canGoForward = false)
        assertTrue(state.canReturnToHome)

        val (atHome, backAction) = NavigationHistoryController.resolveBack(state)
        assertEquals(NavAction.ShowHome("https://site-a.example/"), backAction)
        assertTrue(atHome.isShowingHome)
        assertEquals(BrowserTabState.ABOUT_HOME, atHome.currentUrl)
        assertTrue(atHome.effectiveCanGoForward)

        // Late session location update must NOT knock user off Home
        val afterLateEvent = NavigationHistoryController.onLocationCommitted(atHome, "https://site-a.example/")
        assertTrue(afterLateEvent.isShowingHome)
        assertEquals(BrowserTabState.ABOUT_HOME, afterLateEvent.currentUrl)

        // Refresh on Home stays on Home
        assertEquals(NavAction.RefreshHome, NavigationHistoryController.resolveRefresh(afterLateEvent))
    }

    @Test
    fun home_afterBack_forward_resumesSiteA() {
        var state = TabNavState()
        state = NavigationHistoryController.onNavigateToUrl(state, "https://site-a.example/")
        val (atHome, _) = NavigationHistoryController.resolveBack(state)

        val (resumed, fwdAction) = NavigationHistoryController.resolveForward(atHome)
        assertEquals(NavAction.ResumeSession("https://site-a.example/"), fwdAction)
        assertFalse(resumed.isShowingHome)
        assertEquals("https://site-a.example/", resumed.currentUrl)
        assertTrue(resumed.canReturnToHome)
    }

    @Test
    fun externalTab_back_returnsToHome_insteadOfExiting() {
        val state = TabNavState(
            currentUrl = "https://external.example/page",
            isShowingHome = false,
            canReturnToHome = false,
            sessionCanGoBack = false,
            sessionCanGoForward = false
        )
        assertTrue(state.effectiveCanGoBack)
        val (atHome, action) = NavigationHistoryController.resolveBack(state)
        assertEquals(NavAction.ShowHome("https://external.example/page"), action)
        assertTrue(atHome.isShowingHome)
        assertEquals(BrowserTabState.ABOUT_HOME, atHome.currentUrl)
        assertTrue(atHome.effectiveCanGoForward)
    }
}
