// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.metaai

import app.reseam.facebook.search.bindings.SearchModules
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.MetaAiSettings
import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.appEntry
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.facebook.feed.FeedRule
import app.reseam.patches.facebook.feed.feedFilter
import app.reseam.patches.facebook.feed.hideInFeed
import app.reseam.patches.facebook.graphql.disableQueryVariables
import app.reseam.patches.facebook.graphql.queryVariables
import app.reseam.patches.facebook.search.searchModuleFilter

val hideMetaAi = patch(FacebookPatchStrings.hideMetaAi) {
    description(FacebookPatchStrings.hideMetaAiDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, feedFilter, searchModuleFilter, queryVariables)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Ads,
            FacebookStrings.sectionMetaAi,
            MetaAiSettings.hideInFeed,
            MetaAiSettings.hideQuestions,
            MetaAiSettings.hideInSearch,
            MetaAiSettings.hideCommentSummaries,
            MetaAiSettings.hideInComments,
        ),
    )

    execute {
        hideInFeed(FeedRule(MetaAiSettings.hideInFeed, types = listOf("XFBFBImplicitMetaAIFeedUnit")))
        appEntry { SearchModules.hideMetaAi(string(MetaAiSettings.hideInSearch.key), bool(MetaAiSettings.hideInSearch.default)) }
        disableQueryVariables(
            MetaAiSettings.hideCommentSummaries,
            "fetch_genai_comment_summary",
            "should_fetch_comment_summary",
            "should_fetch_comment_summary_context_token",
            "should_fetch_inline_comments_summary",
        )
        disableQueryVariables(
            MetaAiSettings.hideInComments,
            "enable_meta_ai_invocation",
            "should_fetch_if_viewer_can_prefetch_gen_ai_comment_suggestion",
        )
        disableQueryVariables(
            MetaAiSettings.hideQuestions,
            "enable_gen_ai_deepdive_pill",
            "should_fetch_gen_ai_deep_dive_cta_suggestions",
            "should_fetch_gen_ai_deep_dive_cta_suggestions_preview",
            "should_fetch_gen_ai_deterministic_entry_point",
        )
        disableQueryVariables(
            MetaAiSettings.hideInFeed,
            "should_fetch_meta_ai_context_provider_socket",
            "should_fetch_meta_ai_context_provider_socket_for_sifu",
            "should_fetch_meta_ai_fab_post_context",
            "should_fetch_meta_ai_sharesheet",
            "should_fetch_implicit_meta_ai_feed_unit_fields",
        )
        gate(MetaAiSettings.hideQuestions) {
            questionPills.alwaysReturnNull()
        }
    }
}

// The row of Meta AI questions under a post.
private val questionPills = method("questionPills") { strings("com.facebook.feed.plugins.attachments.deepdivepill.impl.wardrobetryon.WardrobeTryOnPlugin") }
