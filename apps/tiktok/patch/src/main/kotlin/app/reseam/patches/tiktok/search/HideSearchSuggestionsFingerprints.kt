// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.search

import app.reseam.patch.klass
import app.reseam.patch.method

private const val MIDDLE_PAGE = "com.ss.android.ugc.aweme.search.pages.middlepage"

private val suggestWords = klass("$MIDDLE_PAGE.core.viewmodel.SuggestWordsViewModel")

private val plainSuggestionsRequest =
    method("plainSuggestionsRequest") {
        inClass(suggestWords)
        calls {
            owner("com.ss.android.ugc.aweme.search.performance.metrics.SearchMiddleMonitor")
            name("recommendRequestStart")
        }
    }

// Starts either the plain request or its advanced variant ("You may like").
private val suggestionsRequest =
    method("suggestionsRequest") {
        inClass(suggestWords)
        calls(plainSuggestionsRequest)
    }

// The search page's only suggestions loader: it shows cached suggestions, then requests new ones.
internal val suggestionsLoad =
    method("suggestionsLoad") {
        inClass(klass("com.ss.android.ugc.aweme.search.middle.DynamicSingleIntermediateFragmentNew"))
        calls(suggestionsRequest)
    }

internal val searchPagePreload =
    klass("$MIDDLE_PAGE.core.utils.IntermediatePreload").method("enable")
