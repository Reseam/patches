// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.twitch.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object AdsSettings : SettingsGroup(TwitchStrings) {
    val blockVideoAds by toggle(default = true, icon = Vector.lucide("megaphone-off"))
    val blockEmbeddedAds by toggle(default = false, icon = Vector.lucide("monitor-off"))
    val embeddedAdsMethod by
        choice(
            default = "proxy",
            choices =
                listOf(
                    Choice("proxy", TwitchStrings.embeddedAdsMethodProxy),
                    Choice("swap", TwitchStrings.embeddedAdsMethodSwap),
                ),
            icon = Vector.lucide("arrow-right-left"),
        )
    val embeddedAdsProxy by
        choice(
            default = "https://eu.luminous.dev",
            choices =
                listOf(
                    Choice("https://eu.luminous.dev", TwitchStrings.embeddedAdsProxyEuLuminous),
                    Choice("https://eu2.luminous.dev", TwitchStrings.embeddedAdsProxyEu2Luminous),
                    Choice("https://eu3.luminous.dev", TwitchStrings.embeddedAdsProxyEu3Luminous),
                    Choice("https://as.luminous.dev", TwitchStrings.embeddedAdsProxyAsLuminous),
                    Choice("https://lb-eu.cdn-perfprod.com", TwitchStrings.embeddedAdsProxyEuPerfprod),
                    Choice("https://lb-eu2.cdn-perfprod.com", TwitchStrings.embeddedAdsProxyEu2Perfprod),
                    Choice("https://lb-eu3.cdn-perfprod.com", TwitchStrings.embeddedAdsProxyEu3Perfprod),
                    Choice("https://lb-eu4.cdn-perfprod.com", TwitchStrings.embeddedAdsProxyEu4Perfprod),
                    Choice("https://lb-eu5.cdn-perfprod.com", TwitchStrings.embeddedAdsProxyEu5Perfprod),
                    Choice("https://lb-na.cdn-perfprod.com", TwitchStrings.embeddedAdsProxyNaPerfprod),
                    Choice("https://lb-sa.cdn-perfprod.com", TwitchStrings.embeddedAdsProxySaPerfprod),
                    Choice("https://lb-as.cdn-perfprod.com", TwitchStrings.embeddedAdsProxyAsPerfprod),
                    Choice("https://twitch.nadeko.net", TwitchStrings.embeddedAdsProxyNadeko),
                    Choice("https://twitch-al.nadeko.net", TwitchStrings.embeddedAdsProxyAlNadeko),
                    Choice("custom", TwitchStrings.embeddedAdsProxyCustom),
                ),
            icon = Vector.lucide("server"),
        )
    val customEmbeddedAdsProxy by text(default = "", icon = Vector.lucide("link"))
    val swapEmbeddedAdsClientId by
        choice(
            default = "kimne78kx3ncx6brgo4mv6wki5h1ko",
            choices =
                listOf(
                    Choice("kimne78kx3ncx6brgo4mv6wki5h1ko", TwitchStrings.swapEmbeddedAdsClientIdWeb),
                    Choice("kd1unb4b3q4t58fwlpcbzcbnm76a8fp", TwitchStrings.swapEmbeddedAdsClientIdAndroid),
                    Choice("ue6666qo983tsx6so1t0vnawi233wa", TwitchStrings.swapEmbeddedAdsClientIdTv),
                    Choice("85lcqzxpb9bqu9z6ga1ol55du", TwitchStrings.swapEmbeddedAdsClientIdIos),
                    Choice("d6g6o112aam5s8q2di888us9o3kuyh", TwitchStrings.swapEmbeddedAdsClientIdDeveloper),
                    Choice("1t8ink24g3pvtp2cs75qn1vxuk001t", TwitchStrings.swapEmbeddedAdsClientIdAppeals),
                ),
            icon = Vector.lucide("id-card"),
        )
    val ignoreAdEvents by toggle(default = true, icon = Vector.lucide("bell-off"))
}

object PrivacySettings : SettingsGroup(TwitchStrings) {
    val blockAnalytics by toggle(default = true, icon = Vector.lucide("shield"))
}

object UpdateSettings : SettingsGroup(TwitchStrings) {
    val disableUpdatePrompts by toggle(default = true, icon = Vector.lucide("shield-check"))
}

object NavigationSettings : SettingsGroup(TwitchStrings) {
    val startupTab by
        choice(
            default = "home",
            choices =
                listOf(
                    Choice("home", TwitchStrings.startupTabHome),
                    Choice("browse", TwitchStrings.startupTabBrowse),
                    Choice("profile", TwitchStrings.startupTabProfile),
                ),
            icon = Vector.lucide("house"),
        )
    val hideCreateButton by toggle(default = false, icon = Vector.lucide("square-plus"))
}

object FeedSettings : SettingsGroup(TwitchStrings) {
    val hideStoriesShelf by toggle(default = false, icon = Vector.lucide("gallery-horizontal"))
}

object ChatSettings : SettingsGroup(TwitchStrings) {
    val autoClaimRewards by toggle(default = true, icon = Vector.lucide("gift"))
    val hideLeaderboards by toggle(default = false, icon = Vector.lucide("trophy"))
    val hideBitsButtons by toggle(default = false, icon = Vector.lucide("gem"))
    val hideChannelPointsButtons by toggle(default = false, icon = Vector.lucide("coins"))
    val hideCommunityHighlights by toggle(default = false, icon = Vector.lucide("pin-off"))
    val hideUniqueChatBanner by toggle(default = false, icon = Vector.lucide("copy-x"))
    val hideExtensions by toggle(default = false, icon = Vector.lucide("puzzle"))
    val hideChatBadges by toggle(default = false, icon = Vector.lucide("badge-x"))
    val hideWelcomeMessage by toggle(default = true, icon = Vector.lucide("message-square-off"))
    val keepDeletedMessages by toggle(default = true, icon = Vector.lucide("message-square-x"))
    val showTimeoutLength by toggle(default = false, icon = Vector.lucide("timer"))
    val keepChatAfterAClear by toggle(default = false, icon = Vector.lucide("archive"))
    val hideBlockedMessages by toggle(default = false, icon = Vector.lucide("user-x"))
    val shrinkGiantEmotes by toggle(default = false, icon = Vector.lucide("shrink"))
    val thirdPartyEmotes by toggle(default = false, icon = Vector.lucide("sticker"))
    val sevenTvEmotes by toggle(default = true, icon = Vector.lucide("images"))
    val bttvEmotes by toggle(default = true, icon = Vector.lucide("images"))
    val ffzEmotes by toggle(default = true, icon = Vector.lucide("images"))
    val hideSubAndGiftNotices by toggle(default = false, icon = Vector.lucide("party-popper"))
    val hideSharedChatFromOtherChannels by toggle(default = false, icon = Vector.lucide("messages-square"))
    val hideWatchStreaks by toggle(default = false, icon = Vector.lucide("flame"))
    val dontFollowRaids by toggle(default = false, icon = Vector.lucide("anchor"))
}

object LinkSettings : SettingsGroup(TwitchStrings) {
    val cleanShareLinks by toggle(default = true, icon = Vector.lucide("link-2-off"))
}

private val videoQualities =
    listOf(
        Choice("source", TwitchStrings.videoQualitySource),
        Choice("1080", TwitchStrings.videoQuality1080),
        Choice("720", TwitchStrings.videoQuality720),
        Choice("480", TwitchStrings.videoQuality480),
        Choice("360", TwitchStrings.videoQuality360),
        Choice("160", TwitchStrings.videoQuality160),
        Choice("auto", TwitchStrings.videoQualityAuto),
    )

object PlaybackSettings : SettingsGroup(TwitchStrings) {
    val defaultVideoQuality by choice(default = "source", choices = videoQualities, icon = Vector.lucide("monitor-play"))
    val mobileDataQuality by
        choice(
            default = "same",
            choices = listOf(Choice("same", TwitchStrings.videoQualitySameAsWifi)) + videoQualities,
            icon = Vector.lucide("signal"),
        )
    val rememberVideoQuality by toggle(default = true, icon = Vector.lucide("bookmark-check"))
    val refreshStream by toggle(default = true, icon = Vector.lucide("refresh-cw"))
    val showVodChapters by toggle(default = true, icon = Vector.lucide("list-video"))
}

object PlayerOverlaySettings : SettingsGroup(TwitchStrings) {
    val hideClipButton by toggle(default = false, icon = Vector.lucide("clapperboard"))
    val hideCastButton by toggle(default = false, icon = Vector.lucide("cast"))
    val hideShareButton by toggle(default = false, icon = Vector.lucide("share-2"))
    val hideRotateScreenButton by toggle(default = false, icon = Vector.lucide("tablet-smartphone"))
    val hideViewerCount by toggle(default = false, icon = Vector.lucide("eye-off"))
    val hideContentClassificationLabel by toggle(default = true, icon = Vector.lucide("tag"))
    val skipMatureContentWarnings by toggle(default = false, icon = Vector.lucide("fast-forward"))
}

object SubscriptionSettings : SettingsGroup(TwitchStrings) {
    val hideSubscriptionUpsells by toggle(default = true, icon = Vector.lucide("star-off"))
}

object DeveloperSettings : SettingsGroup(TwitchStrings) {
    val debugMode by toggle(default = true, icon = Vector.lucide("bug"))
}
