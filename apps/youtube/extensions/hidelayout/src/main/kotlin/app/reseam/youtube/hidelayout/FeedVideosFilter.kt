// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.youtube.core.PublicPlaylists
import app.reseam.youtube.litho.Badge
import app.reseam.youtube.litho.Card
import app.reseam.youtube.litho.CardFacts
import app.reseam.youtube.litho.FilterRule
import app.reseam.youtube.litho.TreeFact
import app.reseam.youtube.litho.VideoLookup
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.settings.FeedSettings

@Export
class FeedVideosFilter : RecommendationsFilter() {
    init {
        hideRecommendations(FeedSettings.hideFeaturedVideos::value, { Badge.FEATURED in CardFacts.badges[it] })
        hideRecommendations(FeedSettings.hideMembersOnlyVideos::value, { Badge.MEMBERS_ONLY in CardFacts.badges[it] })
        addPathCallbacks(
            FilterRule(FeedSettings.hidePastStreams, *singleCards) {
                it.isCardPart && it.originPage == BrowsePage.SUBSCRIPTIONS && isPastStream(it.buffer)
            },
        )
    }
}

// YouTube keeps a playlist of each channel's streams, named after the channel. A channel without one keeps its videos.
private const val STREAMS_PREFIX = "UULV"
private val streams = VideoLookup("LiveStreams") { channelId -> PublicPlaylists.videoIdsOf(STREAMS_PREFIX + channelId.removePrefix(BrowsePage.CHANNEL_PREFIX)) }
private val videoWithLength = TreeFact { tree -> Card.of(tree)?.takeIf { it.lengthSeconds(tree) != null }?.tap(tree)?.videoId }

// A card says this in words only, so its channel's streams are asked for. It shows until they are known.
private fun isPastStream(tree: ByteArray): Boolean {
    val videoId = videoWithLength[tree] ?: return false
    return CardFacts.channelId[tree]?.let(streams::get)?.contains(videoId) == true
}
