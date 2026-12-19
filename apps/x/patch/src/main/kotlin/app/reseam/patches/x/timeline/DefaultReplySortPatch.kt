// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xApi
import app.reseam.patches.x.core.xSettings
import app.reseam.x.postdetail.bindings.ReplySort
import app.reseam.x.postfilters.bindings.PostFilters
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

val defaultReplySort = patch(XPatchStrings.defaultReplySort) {
    description(XPatchStrings.defaultReplySortDescription)
    compatibleWith(X)
    dependsOn(xApi)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.defaultReplySort, TimelineSettings.rememberReplySort))

    execute {
        appEntry { PostFilters.orderReplyChains() }
        // Post detail reads Relevance for its saved sort and its conversation prefetch, the timeline repository and
        // the header's sort label each once more. All must agree, or the first page and the pages after it are
        // ranked differently. A sort picked there updates the repository and the label.
        for (start in listOf(conversationPrefetch, timelineRepositoryDefaults, replySortLabel)) {
            start.points { field { owner(replySort.descriptor); name("Relevance") } }.forEach {
                captureAs("sort", replySort.descriptor)
                    .after { capture("sort").assign(ReplySort.initial(capture("sort")).cast(replySort.descriptor)) }
            }
        }

        gate(TimelineSettings.rememberReplySort) {
            changeReplySorting.before { ReplySort.remember(param(0)) }
        }
    }
}

private val replySort = klass("replySort") { enumConstants("Relevance", "Recency", "Likes") }

private val conversationPrefetch = method("conversationPrefetch") {
    strings("PrefetchedConversationRequest", "Conversation request started for post ")
    accesses { owner(replySort.descriptor); name("Relevance") }
}

// Builds the timeline repository and binds the header's sort callback by Kotlin's kept reference name.
private val conversationTimeline = method("conversationTimeline") {
    strings("changeReplySorting(Lcom/x/models/TimelineRankingMode;)V")
}

// The repository factory's default-arguments stub it calls, which passes Relevance when no sort is given.
private val timelineRepositoryDefaults = method("timelineRepositoryDefaults") {
    calledBy(conversationTimeline)
    accesses { owner(replySort.descriptor); name("Relevance") }
}

// The header's `rememberSaveable { mutableStateOf(Relevance) }` initializer.
private val replySortLabel = method("replySortLabel") {
    name("invoke")
    paramCount(0)
    accesses { owner(replySort.descriptor); name("Relevance") }
}

// The header's sort callback: it stores the picked sort in the repository, then refreshes the timeline.
private val changeReplySorting = method("changeReplySorting") {
    params(replySort.descriptor)
    strings("timelineRepository", "defaultUrtTimelineComponent")
}
