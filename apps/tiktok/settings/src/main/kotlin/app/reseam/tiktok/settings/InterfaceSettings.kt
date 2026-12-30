// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.tiktok.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object InterfaceSettings : SettingsGroup(TikTokStrings) {
    val alwaysShowSeekBar by toggle(default = true, icon = Vector.lucide("sliders-horizontal"))
    val easierPhotoProfileSwipe by toggle(default = false, icon = Vector.lucide("move-horizontal"))
    val hideLiveButton by toggle(default = false, icon = Vector.lucide("radio"))
    val hideRewardsIcon by toggle(default = false, icon = Vector.lucide("gift"))
    val hideVideoSearchBar by toggle(default = false, icon = Vector.lucide("search-x"))

    val alwaysTranslateComments by toggle(default = false, icon = Vector.lucide("languages"))
    val disableAutomaticKeyboard by toggle(default = false, icon = Vector.lucide("keyboard-off"))
    val hideCommentAnimations by toggle(default = false, icon = Vector.lucide("party-popper"))
    val hideCommentSuggestions by toggle(default = false, icon = Vector.lucide("sticker"))
    val hideQuickComments by toggle(default = false, icon = Vector.lucide("face-slightly-smiling-plus"))
    val overlayComments by toggle(default = false, icon = Vector.lucide("layers"))
    val showPollResults by toggle(default = false, icon = Vector.lucide("chart-no-axes-column"))

    val disableCaptionHashtags by toggle(default = false, icon = Vector.lucide("link-2-off"))
    val hideCaptionSearches by toggle(default = false, icon = Vector.lucide("text-search"))
    val showUploadDate by toggle(default = true, icon = Vector.lucide("clock"))

    val disableCommentLongPress by toggle(default = false, icon = Vector.lucide("message-circle-off"))
    val disableLikeLongPress by toggle(default = false, icon = Vector.lucide("hand"))
    val hideEngagementCounts by toggle(default = false, icon = Vector.lucide("hash"))
    val hideFollowButton by toggle(default = false, icon = Vector.lucide("user-x"))
    val hideStoryRing by toggle(default = false, icon = Vector.lucide("circle-dot"))
    val hideTakoButton by toggle(default = false, icon = Vector.lucide("bot-off"))
    val hideLikeButton by toggle(default = false, icon = Vector.lucide("heart-off"))
    val hideAuthorPicture by
        toggle(
            default = false,
            icon = Vector.lucide("circle-user"),
            covers = listOf(hideFollowButton, hideStoryRing),
        )
    val hideCommentButton by toggle(default = false, icon = Vector.lucide("message-circle-x"))
    val hideSaveButton by toggle(default = false, icon = Vector.lucide("bookmark-x"))
    val hideShareButton by toggle(default = false, icon = Vector.lucide("share-2"))
    val hideSoundDisc by toggle(default = false, icon = Vector.lucide("disc-3"))
    val previousLikeAnimation by toggle(default = false, icon = Vector.lucide("heart"))
    val showExactCounts by toggle(default = false, icon = Vector.lucide("chart-no-axes-column"))

    val disableTako by
        toggle(
            default = false,
            icon = Vector.lucide("message-square-off"),
            covers = listOf(hideTakoButton),
        )
    val hideAiFeatures by toggle(default = false, icon = Vector.lucide("sparkles"))
    val removeAppShortcuts by toggle(default = false, icon = Vector.lucide("list-x"))
    val hideNotificationPrompts by toggle(default = true, icon = Vector.lucide("bell-off"))
    val hideRegionPopups by toggle(default = true, icon = Vector.lucide("triangle-alert"))
    val hideSurveys by toggle(default = true, icon = Vector.lucide("clipboard-x"))

    val hideProfileSuggestions by toggle(default = false, icon = Vector.lucide("user-round-x"))
    val sortProfilesByOldest by toggle(default = true, icon = Vector.lucide("arrow-up-narrow-wide"))

    val disableSearchAutoplay by toggle(default = false, icon = Vector.lucide("circle-pause"))
    val hideTrendingSearches by toggle(default = false, icon = Vector.lucide("trending-up"))
    val hidePopularLive by toggle(default = false, icon = Vector.lucide("radio"))
    val hideViralSongs by toggle(default = false, icon = Vector.lucide("audio-lines"))
    val hideMoviesAndShows by toggle(default = false, icon = Vector.lucide("clapperboard"))
    val hideCreationIdeas by toggle(default = false, icon = Vector.lucide("lightbulb"))
    val hideExplore by toggle(default = false, icon = Vector.lucide("compass"))
    val hideVoiceSearch by toggle(default = false, icon = Vector.lucide("mic-off"))
    val hideVisualSearch by toggle(default = false, icon = Vector.lucide("camera-off"))
    val hideSearchSuggestions by toggle(default = false, icon = Vector.lucide("search-x"))
}
