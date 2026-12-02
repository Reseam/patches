// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

private val tabChoices = listOf(
    Choice("default", FacebookStrings.tabDefault),
    Choice("feed", FacebookStrings.tabFeed),
    Choice("video", FacebookStrings.tabVideo),
    Choice("marketplace", FacebookStrings.tabMarketplace),
    Choice("friends", FacebookStrings.tabFriends),
    Choice("notifications", FacebookStrings.tabNotifications),
    Choice("groups", FacebookStrings.tabGroups),
    Choice("profile", FacebookStrings.tabProfile),
    Choice("feeds", FacebookStrings.tabFeeds),
    Choice("events", FacebookStrings.tabEvents),
    Choice("gaming", FacebookStrings.tabGaming),
    Choice("dating", FacebookStrings.tabDating),
    Choice("saved", FacebookStrings.tabSaved),
    Choice("menu", FacebookStrings.tabMenu),
)

object NavigationSettings : SettingsGroup(FacebookStrings) {
    val hideVideoTab by toggle(default = false, icon = Vector.lucide("clapperboard"))
    val hideMarketplaceTab by toggle(default = false, icon = Vector.lucide("store"))
    val hideFriendsTab by toggle(default = false, icon = Vector.lucide("users"))
    val hideNotificationsTab by toggle(default = false, icon = Vector.lucide("bell"))
    val hideGroupsTab by toggle(default = false, icon = Vector.lucide("users-round"))
    val hideProfileTab by toggle(default = false, icon = Vector.lucide("circle-user"))
    val hideFeedsTab by toggle(default = false, icon = Vector.lucide("rows-3"))
    val hideSearchTab by toggle(default = false, icon = Vector.lucide("search"))
    val hideSavedTab by toggle(default = false, icon = Vector.lucide("bookmark"))
    val hideEventsTab by toggle(default = false, icon = Vector.lucide("calendar"))
    val hideGamingTab by toggle(default = false, icon = Vector.lucide("gamepad-2"))
    val hideDatingTab by toggle(default = false, icon = Vector.lucide("heart"))
    val hideJobsTab by toggle(default = false, icon = Vector.lucide("briefcase"))
    val hideProfessionalTab by toggle(default = false, icon = Vector.lucide("chart-line"))
    val hideCreatorTab by toggle(default = false, icon = Vector.lucide("square-plus"))
    val hideAdCenterTab by toggle(default = false, icon = Vector.lucide("megaphone"))
    val hideDiscoverTab by toggle(default = false, icon = Vector.lucide("compass"))

    val firstTab by choice(default = "default", choices = tabChoices, icon = Vector.lucide("panel-bottom"))
    val secondTab by choice(default = "default", choices = tabChoices, icon = Vector.lucide("panel-bottom"))
    val thirdTab by choice(default = "default", choices = tabChoices, icon = Vector.lucide("panel-bottom"))
    val fourthTab by choice(default = "default", choices = tabChoices, icon = Vector.lucide("panel-bottom"))
    val fifthTab by choice(default = "default", choices = tabChoices, icon = Vector.lucide("panel-bottom"))
    val sixthTab by choice(default = "default", choices = tabChoices, icon = Vector.lucide("panel-bottom"))

    val startupTab by choice(default = "default", choices = tabChoices, icon = Vector.lucide("house"))

    val focus by
        choice(
            default = "off",
            choices = listOf(
                Choice("off", FacebookStrings.focusOff),
                Choice("marketplace", FacebookStrings.focusMarketplace),
                Choice("events", FacebookStrings.focusEvents),
            ),
            icon = Vector.lucide("store"),
        )

    val hideVideoBadge by toggle(default = true, icon = Vector.lucide("clapperboard"))
    val hideNotificationsBadge by toggle(default = false, icon = Vector.lucide("bell"))
    val hideFriendsBadge by toggle(default = false, icon = Vector.lucide("users"))
    val hideMarketplaceBadge by toggle(default = false, icon = Vector.lucide("store"))
    val hideGroupsBadge by toggle(default = false, icon = Vector.lucide("users-round"))
    val hideFeedsBadge by toggle(default = false, icon = Vector.lucide("rows-3"))
    val hideGamingBadge by toggle(default = false, icon = Vector.lucide("gamepad-2"))
    val hideProfileBadge by toggle(default = false, icon = Vector.lucide("circle-user"))
    val hideMenuBadge by toggle(default = false, icon = Vector.lucide("menu"))
}
