// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.feed

import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.reddit.settings.RedditSettings
import app.reseam.patches.reddit.core.feedSectionContent
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.settings.RedditStrings

val hideRecommendedCommunities = patch(RedditPatchStrings.hideRecommendedCommunities) {
    description(RedditPatchStrings.hideRecommendedCommunitiesDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionFeed, RedditSettings.hideRecommendedCommunities))

    execute {
        gate(RedditSettings.hideRecommendedCommunities) { recommendationSections.forEach { it.alwaysReturn() } }
    }
}

// "recomendation" is Reddit's spelling.
private val recommendationSections = listOf("community_recomendation_section_", "content_forward_community_recommendation_section_")
    .map(::feedSectionContent)
