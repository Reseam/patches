// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object AppearanceSettings : SettingsGroup(YouTubeStrings, YOUTUBE_KEYS) {
    val sbTallSegments by toggle(default = false)
    val sbSponsorColor by color(default = 0xCC00D400, opacity = true)
    val sbSelfpromoColor by color(default = 0xCCFFFF00, opacity = true)
    val sbInteractionColor by color(default = 0xCCCC00FF, opacity = true)
    val sbPoiHighlightColor by color(default = 0xCCFF1684, opacity = true)
    val sbIntroColor by color(default = 0xCC00FFFF, opacity = true)
    val sbOutroColor by color(default = 0xCC0202ED, opacity = true)
    val sbPreviewColor by color(default = 0xCC008FD6, opacity = true)
    val sbHookColor by color(default = 0xCC395699, opacity = true)
    val sbFillerColor by color(default = 0xCC7300FF, opacity = true)
    val sbMusicOfftopicColor by color(default = 0xCCFF9900, opacity = true)
    val altThumbnailHome by choice(default = "ORIGINAL", choices = thumbnailChoices)
    val altThumbnailSubscriptions by choice(default = "ORIGINAL", choices = thumbnailChoices)
    val altThumbnailLibrary by choice(default = "ORIGINAL", choices = thumbnailChoices)
    val altThumbnailPlayer by choice(default = "ORIGINAL", choices = thumbnailChoices)
    val altThumbnailSearch by choice(default = "ORIGINAL", choices = thumbnailChoices)
    val altThumbnailDearrowApiUrl by
        text(default = "https://dearrow-thumb.ajay.app/api/v1/getThumbnail")
    val altThumbnailDearrowConnectionToast by toggle(default = true)
    val dearrowTitles by toggle(default = false)
    val altThumbnailStillsFast by toggle(default = false)
    val altThumbnailStillsTime by
        choice(
            default = "MIDDLE",
            choices =
                listOf(
                    Choice("BEGINNING", YouTubeStrings.altThumbnailStillsTimeBeginning),
                    Choice("MIDDLE", YouTubeStrings.altThumbnailStillsTimeMiddle),
                    Choice("END", YouTubeStrings.altThumbnailStillsTimeEnd),
                ),
        )
    val changeStartPage by
        choice(
            default = "",
            choices =
                listOf(
                    Choice("", YouTubeStrings.changeStartPageDefault),
                    Choice("FEsubscriptions", YouTubeStrings.changeStartPageFesubscriptions),
                    Choice("FEchannels", YouTubeStrings.changeStartPageFechannels),
                    Choice("FEhistory", YouTubeStrings.changeStartPageFehistory),
                    Choice("FElibrary", YouTubeStrings.changeStartPageFelibrary),
                    Choice(
                        "FEplaylist_aggregation",
                        YouTubeStrings.changeStartPageFeplaylistAggregation,
                    ),
                    Choice("FEactivity", YouTubeStrings.changeStartPageFeactivity),
                    Choice("VLWL", YouTubeStrings.changeStartPageVlwl),
                    Choice("VLLL", YouTubeStrings.changeStartPageVlll),
                    Choice(
                        "com.google.android.youtube.action.open.search",
                        YouTubeStrings.changeStartPageComGoogleAndroidYoutubeActionOpenSearch,
                    ),
                    Choice(
                        "com.google.android.youtube.action.open.shorts",
                        YouTubeStrings.changeStartPageComGoogleAndroidYoutubeActionOpenShorts,
                    ),
                ),
        )
    val changeStartPageAlways by toggle(default = false)
    val homeTabs by
        choice(
            default = "",
            choices =
                listOf(
                    Choice("", YouTubeStrings.homeTabsDefault),
                    Choice("NEW", YouTubeStrings.homeTabsNew),
                    Choice("OLD", YouTubeStrings.homeTabsOld),
                ),
        )
    val bottomBar by
        choice(
            default = "",
            choices =
                listOf(
                    Choice("", YouTubeStrings.bottomBarDefault),
                    Choice("GLASS", YouTubeStrings.bottomBarGlass),
                ),
        )
    val videoCards by
        choice(
            default = "",
            choices =
                listOf(
                    Choice("", YouTubeStrings.videoCardsDefault),
                    Choice("NEW", YouTubeStrings.videoCardsNew),
                    Choice("OLD", YouTubeStrings.videoCardsOld),
                ),
        )
    val oldYouTab by toggle(default = false)
    val changeFormFactor by
        choice(
            default = "",
            choices =
                listOf(
                    Choice("", YouTubeStrings.changeFormFactorDefault),
                    Choice("0", YouTubeStrings.changeFormFactor0),
                    Choice("1", YouTubeStrings.changeFormFactor1),
                    Choice("2", YouTubeStrings.changeFormFactor2),
                    Choice("4", YouTubeStrings.changeFormFactor4),
                ),
        )
    val longPressToSelectText by toggle(default = false)
    val keepPostImagesZoomed by toggle(default = false)
    val openPostImagesFullscreen by toggle(default = false)
    val hideStatusBar by toggle(default = false)
    val appAnimations by
        choice(
            default = "",
            choices =
                listOf(
                    Choice("", YouTubeStrings.appAnimationsDefault),
                    Choice("ON", YouTubeStrings.appAnimationsOn),
                    Choice("OFF", YouTubeStrings.appAnimationsOff),
                ),
        )
    val refreshRate by
        choice(
            default = "",
            choices =
                listOf(
                    Choice("", YouTubeStrings.refreshRateDefault),
                    Choice("60", YouTubeStrings.refreshRate60),
                    Choice("90", YouTubeStrings.refreshRate90),
                    Choice("120", YouTubeStrings.refreshRate120),
                    Choice("144", YouTubeStrings.refreshRate144),
                ),
        )
    val bypassImageRegionRestrictions by toggle(default = false)
    val hideHomeButton by toggle(default = false)
    val hideShortsButton by toggle(default = true)
    val hideCreateButton by toggle(default = true)
    val hideSubscriptionsButton by toggle(default = false)
    val hideNotificationsButton by toggle(default = false)
    val hideLibraryButton by toggle(default = false)
    val longPressYouForAccounts by toggle(default = false)
    val switchCreateWithNotificationsButton by toggle(default = true)
    val hideNavigationButtonLabels by toggle(default = false)
    val narrowNavigationButtons by toggle(default = false)
    val navigationBarAnimations by toggle(default = false)
    val keepNavigationBarVisible by toggle(default = false)
    val disableTranslucentStatusBar by toggle(default = false)
    val disableTranslucentNavigationBarLight by toggle(default = false)
    val disableTranslucentNavigationBarDark by toggle(default = false)
    val hideToolbarCreateButton by toggle(default = true)
    val hideToolbarNotificationButton by toggle(default = false)
    val hideToolbarSearchButton by toggle(default = false)
    val hideToolbarMessagesButton by toggle(default = true)
    val wideSearchBar by toggle(default = false)
    val gradientLoadingScreen by toggle(default = false)
    val splashScreenAnimationStyle by
        choice(
            default = "1",
            choices =
                listOf(
                    Choice("0", YouTubeStrings.splashScreenAnimationStyle0),
                    Choice("1", YouTubeStrings.splashScreenAnimationStyle1),
                    Choice("2", YouTubeStrings.splashScreenAnimationStyle2),
                    Choice("3", YouTubeStrings.splashScreenAnimationStyle3),
                    Choice("4", YouTubeStrings.splashScreenAnimationStyle4),
                    Choice("5", YouTubeStrings.splashScreenAnimationStyle5),
                    Choice("6", YouTubeStrings.splashScreenAnimationStyle6),
                    Choice("7", YouTubeStrings.splashScreenAnimationStyle7),
                    Choice("8", YouTubeStrings.splashScreenAnimationStyle8),
                ),
        )
    val customBrandingName by
        choice(
            default = "2",
            choices =
                listOf(
                    Choice("1", Verbatim("YouTube")),
                    Choice("2", Verbatim("YouTube Reseam")),
                    Choice("3", Verbatim("YT Reseam")),
                    Choice("4", Verbatim("YT")),
                ),
        )
    val customBrandingIcon by
        choice(
            default = "original",
            choices =
                listOf(
                    Choice("original", YouTubeStrings.customBrandingIconOriginal),
                    Choice("reseam", YouTubeStrings.customBrandingIconReseam),
                    Choice("green", YouTubeStrings.customBrandingIconGreen),
                ),
        )
    val changeHeaderLogo by
        choice(
            default = "default",
            choices =
                listOf(
                    Choice("default", YouTubeStrings.changeHeaderLogoDefault),
                    Choice("premium", YouTubeStrings.changeHeaderLogoPremium),
                    Choice("reseam", YouTubeStrings.changeHeaderLogoReseam),
                    Choice("reseam_logo", YouTubeStrings.changeHeaderLogoReseamLogo),
                    Choice("reseam_wordmark", YouTubeStrings.changeHeaderLogoReseamWordmark),
                ),
        )
    val hideSettingsAccountSwitcher by toggle(default = false)
    val hideSettingsFamilyCenter by toggle(default = false)
    val hideSettingsPremium by toggle(default = false)
    val hideSettingsPurchases by toggle(default = false)
    val hideSettingsBilling by toggle(default = false)
    val hideSettingsBadges by toggle(default = false)
    val hideSettingsYourData by toggle(default = false)
    val hideSettingsConnectedApps by toggle(default = false)
    val hideSettingsExperimentalFeatures by toggle(default = false)
    val hideSettingsWatchOnTv by toggle(default = false)
    val hideSettingsHelp by toggle(default = false)
    val hideSettingsSendFeedback by toggle(default = false)
}
