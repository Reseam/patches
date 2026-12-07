// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.search

import app.reseam.patch.klass
import app.reseam.patch.method

private const val MIDDLE_PAGE = "com.ss.android.ugc.aweme.search.pages.middlepage"

internal val suggestionsRequest =
    method("suggestionsRequest") {
        inClass(klass("$MIDDLE_PAGE.core.viewmodel.SuggestWordsViewModel"))
        calls {
            owner("com.ss.android.ugc.aweme.search.performance.metrics.SearchMiddleMonitor")
            name("recommendRequestStart")
        }
    }

internal val searchPagePreload =
    klass("$MIDDLE_PAGE.core.utils.IntermediatePreload").method("enable")
