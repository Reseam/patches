// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.search

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.search.bindings.SearchPage
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val MIDDLE_PAGE = "com.ss.android.ugc.aweme.search.pages.middlepage"
private const val SEARCH_PAGE = "com.ss.android.ugc.aweme.search.middle"

val hideSearchSuggestions =
    patch(TikTokPatchStrings.hideSearchSuggestions) {
        description(TikTokPatchStrings.hideSearchSuggestionsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionSearch,
                InterfaceSettings.hideSearchSuggestions,
            ),
        )

        execute {
            gate(InterfaceSettings.hideSearchSuggestions) {
                suggestionsLoad.alwaysReturn()
                searchPagePreload.alwaysReturn(false)
                // Without suggestions, both versions of the list still show their title.
                searchPageCreated.after { SearchPage.collapse(thisObject.call(suggestionsRow)) }
                showNativeSuggestions.alwaysReturn()
            }
        }
    }

private val suggestWords = klass("$MIDDLE_PAGE.core.viewmodel.SuggestWordsViewModel")

private val plainSuggestionsRequest =
    method("plainSuggestionsRequest") {
        inClass(suggestWords)
        calls {
            owner("com.ss.android.ugc.aweme.search.performance.metrics.SearchMiddleMonitor")
            name("recommendRequestStart")
        }
        returns(Type.Void)
    }

private val suggestionsRequest =
    method("suggestionsRequest") {
        inClass(suggestWords)
        calls(plainSuggestionsRequest)
    }

// Shows cached suggestions before it requests new ones.
private val suggestionsLoad =
    method("suggestionsLoad") {
        inClass(klass("$SEARCH_PAGE.DynamicSingleIntermediateFragmentNew"))
        calls(suggestionsRequest)
    }

private val searchPage = klass("$SEARCH_PAGE.AbstractSearchIntermediateFragmentNew")

private val searchPageCreated = searchPage.method("onViewCreated")

private val suggestionsRow =
    method("suggestionsRow") {
        inClass(searchPage)
        params()
        returns("android.view.ViewGroup")
    }

private val showNativeSuggestions =
    method("showNativeSuggestions") {
        paramCount(1)
        returns(Type.Void)
        calls(suggestionsRow)
        accesses { type("$SEARCH_PAGE.DynamicSingleIntermediateFragmentNew") }
    }

private val searchPagePreload =
    klass("$MIDDLE_PAGE.core.utils.IntermediatePreload").method("enable") { returns(Type.Boolean) }
