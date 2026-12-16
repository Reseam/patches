// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.features

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.skipWhen
import app.reseam.patches.reddit.core.feedSectionContent
import app.reseam.reddit.search.bindings.SearchTabs
import app.reseam.reddit.settings.RedditSettings

private const val SEARCH_RESULTS = "com.reddit.search.combined.ui.CombinedSearchResultsViewModel"
private const val TAB_ICON = "com.reddit.search.domain.model.usermodifiers.PresentationType\$SearchNavigationListItem\$IconIndicator"

/** Hides what Reddit's servers add to search results for Answers, which no flag turns off: the Ask tab and the AI answer. */
internal fun hideSearchAnswers() {
    searchTabs.point { newInstance(searchTab.descriptor) }
        .next { invokeVirtual { owner("java.util.ArrayList"); name("add") } }
        .captureArgumentAs("tab", 1)
        .skipWhen { SearchTabs.isHidden(capture("tab").cast(searchTab.descriptor).fieldOfType(TAB_ICON)) }
    gate(RedditSettings.hideAnswers) { answerSections.forEach { it.alwaysReturn() } }
}

private val searchTab = klass("searchTab") { strings("SearchNavigationItemViewStateImpl(iconIndicator=") }
private val searchTabs = method("searchTabs") {
    inClass(klass(SEARCH_RESULTS))
    calls(searchTab.method("<init>"))
}

private val answerSections = listOf("SearchAnswersPreviewSection(viewState=", "SearchAnswersPreviewStreamingSection(viewState=")
    .map(::feedSectionContent)
