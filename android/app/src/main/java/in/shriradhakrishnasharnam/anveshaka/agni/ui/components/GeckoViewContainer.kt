/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 B. R. Shriradhakrishnasharnam & Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.anveshaka.agni.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

@Composable
fun GeckoViewContainer(
    session: GeckoSession?,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            GeckoView(context).apply {
                isFocusable = true
                isFocusableInTouchMode = true
                if (session != null) {
                    runCatching { setSession(session) }
                }
            }
        },
        update = { view ->
            runCatching {
                if (view.session !== session) {
                    if (view.session != null) {
                        view.releaseSession()
                    }
                    if (session != null) {
                        view.setSession(session)
                    }
                }
            }
        },
        onRelease = { view ->
            runCatching {
                if (view.session != null) {
                    view.releaseSession()
                }
            }
        }
    )
}
