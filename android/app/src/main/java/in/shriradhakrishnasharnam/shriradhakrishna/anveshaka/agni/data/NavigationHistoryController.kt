/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 * Founder: B. R. Shriradhakrishnasharnam
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data

/**
 * Pure-Kotlin strict Back / Forward / Refresh navigation state machine for a single tab.
 *
 * Guarantees:
 * - Refresh on Home ONLY refreshes Home UI (never reloads stale session / omnibox text).
 * - Refresh on a webpage calls GeckoSession.reload() exclusively.
 * - Navigating from Home -> Site A -> Back returns to Home while keeping forwardResumeUrl = Site A,
 *   so Forward resumes Site A and Refresh on Home stays on Home.
 * - Navigating Site A -> Site B -> Back stays on Site A with canGoForward = true.
 */
data class TabNavState(
    val currentUrl: String = BrowserTabState.ABOUT_HOME,
    val isShowingHome: Boolean = true,
    val isReaderMode: Boolean = false,
    val isCrashed: Boolean = false,
    val canReturnToHome: Boolean = false,
    val forwardResumeUrl: String? = null,
    val sessionCanGoBack: Boolean = false,
    val sessionCanGoForward: Boolean = false
) {
    val effectiveCanGoBack: Boolean
        get() = isReaderMode || (!isShowingHome && (sessionCanGoBack || canReturnToHome))

    val effectiveCanGoForward: Boolean
        get() = if (isShowingHome) forwardResumeUrl != null else sessionCanGoForward
}

sealed interface NavAction {
    data object None : NavAction
    data object ExitReaderMode : NavAction
    data object GoBackSession : NavAction
    data object GoForwardSession : NavAction
    data class ShowHome(val rememberForwardUrl: String?) : NavAction
    data class ResumeSession(val url: String) : NavAction
    data object RefreshHome : NavAction
    data object RecoverCrashed : NavAction
    data object ReloadSession : NavAction
}

object NavigationHistoryController {

    fun onNavigateToUrl(state: TabNavState, newUrl: String): TabNavState {
        val isHome = newUrl == BrowserTabState.ABOUT_HOME || newUrl.isBlank()
        if (isHome) {
            return state.copy(
                currentUrl = BrowserTabState.ABOUT_HOME,
                isShowingHome = true,
                isReaderMode = false,
                isCrashed = false,
                // Visiting Home explicitly (Home button / omnibox) keeps forward unset unless Back triggered it.
                forwardResumeUrl = null
            )
        }
        val cameFromHome = state.isShowingHome || state.canReturnToHome
        return state.copy(
            currentUrl = newUrl,
            isShowingHome = false,
            isReaderMode = false,
            isCrashed = false,
            canReturnToHome = cameFromHome,
            forwardResumeUrl = null
        )
    }

    fun onLocationCommitted(state: TabNavState, url: String): TabNavState {
        if (url.isBlank() || url == "about:blank") return state
        // Ignore late session location updates while the user intentionally sits on Home.
        if (state.isShowingHome && state.forwardResumeUrl != null) {
            return state
        }
        val isHome = url == BrowserTabState.ABOUT_HOME
        return state.copy(
            currentUrl = url,
            isShowingHome = isHome,
            isCrashed = false
        )
    }

    fun onSessionHistoryFlags(
        state: TabNavState,
        canGoBack: Boolean,
        canGoForward: Boolean
    ): TabNavState = state.copy(
        sessionCanGoBack = canGoBack,
        sessionCanGoForward = canGoForward
    )

    fun resolveBack(state: TabNavState): Pair<TabNavState, NavAction> {
        if (state.isReaderMode) {
            return state.copy(isReaderMode = false) to NavAction.ExitReaderMode
        }
        if (state.isShowingHome) {
            return state to NavAction.None
        }
        if (state.sessionCanGoBack) {
            return state.copy(isCrashed = false) to NavAction.GoBackSession
        }
        if (state.canReturnToHome) {
            val remembered = state.currentUrl.takeUnless {
                it.isBlank() || it == BrowserTabState.ABOUT_HOME
            }
            return state.copy(
                currentUrl = BrowserTabState.ABOUT_HOME,
                isShowingHome = true,
                isReaderMode = false,
                isCrashed = false,
                forwardResumeUrl = remembered
            ) to NavAction.ShowHome(remembered)
        }
        return state to NavAction.None
    }

    fun resolveForward(state: TabNavState): Pair<TabNavState, NavAction> {
        if (state.isShowingHome) {
            val resume = state.forwardResumeUrl ?: return state to NavAction.None
            return state.copy(
                currentUrl = resume,
                isShowingHome = false,
                isReaderMode = false,
                canReturnToHome = true,
                forwardResumeUrl = null
            ) to NavAction.ResumeSession(resume)
        }
        if (state.sessionCanGoForward) {
            return state.copy(isCrashed = false) to NavAction.GoForwardSession
        }
        return state to NavAction.None
    }

    fun resolveRefresh(state: TabNavState): NavAction {
        if (state.isShowingHome) {
            return NavAction.RefreshHome
        }
        if (state.isCrashed) {
            return NavAction.RecoverCrashed
        }
        return NavAction.ReloadSession
    }
}
