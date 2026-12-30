// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object FeedSettings : SettingsGroup(YouTubeStrings, YOUTUBE_KEYS) {
    val goToChannelMenuItem by toggle(default = false)
    val moveMenuItems by toggle(default = false)
    val holdToReorder by toggle(default = false)
    val hideAlbumCards by toggle(default = false)
    val hideArtistCards by toggle(default = false)
    val hideChipsShelf by toggle(default = true)
    val hideCommunityPosts by toggle(default = false)
    val hideCompactBanner by toggle(default = true)
    val hideCreatorStoreShelf by toggle(default = true)
    val hideCrowdfundingBox by toggle(default = false)
    val hideDoodles by toggle(default = false)
    val hideEmergencyBox by toggle(default = true)
    val hideExpandableCard by toggle(default = true)
    val hideFeaturedVideos by toggle(default = false)
    val hideFeedFlyoutMenu by toggle(default = false)
    val hideFeedFlyoutMenuFilterStrings by text(default = "", multiline = true)
    val hideFilterBarFeedInFeed by toggle(default = false)
    val hideFilterBarFeedInHistory by toggle(default = false)
    val hideFilterBarFeedInRelatedVideos by toggle(default = false)
    val hideFilterBarFeedInSearch by toggle(default = false)
    val hideFloatingMicrophoneButton by toggle(default = true)
    val hideForYouShelf by toggle(default = false)
    val hideGetPremiumButton by toggle(default = true)
    val hideHomePlaylists by toggle(default = false)
    val hideHorizontalShelves by toggle(default = true)
    val hideImageShelf by toggle(default = true)
    val hideIncognitoBar by toggle(default = false)
    val hideLatestPosts by toggle(default = true)
    val hideLatestVideosButton by toggle(default = false)
    val hideLiveChatReplayButton by toggle(default = false)
    val hideMedicalPanels by toggle(default = true)
    val hideMembersOnlyVideos by toggle(default = false)
    val hideMixPlaylists by toggle(default = true)
    val hideMoviesSection by toggle(default = true)
    val hidePastStreams by toggle(default = false)
    val hidePlayables by toggle(default = true)
    val hideSearchAskButton by toggle(default = false)
    val hideShowMoreButton by toggle(default = true)
    val hideSubscribedChannelsBar by toggle(default = false)
    val hideSurveys by toggle(default = true)
    val hideTicketShelf by toggle(default = false)
    val hideTimedReactions by toggle(default = true)
    val hideVideoRecommendationLabels by toggle(default = true)
    val hideViewCount by toggle(default = false)
    val hideVisualSpacer by toggle(default = true)
    val hideWebSearchResults by toggle(default = true)
    val hideYouMayLikeSection by toggle(default = true)
    val liveRingsOpenChannel by toggle(default = false)
    val playbackInFeedsOnTablets by toggle(default = false)
    val removeFeedScrollSpeedLimit by toggle(default = true)
    val stopAutomaticFeedRefresh by toggle(default = false)
    val videosPerRowPortrait by choice(default = "", choices = videosPerRow)
    val videosPerRowLandscape by choice(default = "", choices = videosPerRow)
    val uploadDates by
        choice(
            default = "",
            choices =
                listOf(
                    Choice("", YouTubeStrings.uploadDatesDefault),
                    Choice("DATE", YouTubeStrings.uploadDatesDate),
                    Choice("MONTH", YouTubeStrings.uploadDatesMonth),
                ),
        )
}

private val videosPerRow =
    listOf(Choice("", YouTubeStrings.videosPerRowDefault)) + ('1'..'4').map { Choice(it.toString(), Verbatim(it.toString())) }
