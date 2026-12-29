// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object NavigationSettings : SettingsGroup(InstagramStrings) {
    val firstTab by choice(default = "home", choices = navigationTabs, icon = Vector.lucide("panel-bottom"))
    val secondTab by choice(default = "reels", choices = navigationTabs, icon = Vector.lucide("panel-bottom"))
    val thirdTab by choice(default = "messages", choices = navigationTabs, icon = Vector.lucide("panel-bottom"))
    val fourthTab by choice(default = "search", choices = navigationTabs, icon = Vector.lucide("panel-bottom"))
    val fifthTab by choice(default = "profile", choices = navigationTabs, icon = Vector.lucide("panel-bottom"))
    val barStyle by
        choice(
            default = "instagram",
            choices =
                listOf(
                    Choice("instagram", InstagramStrings.barStyleInstagram),
                    Choice("floating", InstagramStrings.barStyleFloating),
                    Choice("glass", InstagramStrings.barStyleGlass),
                    Choice("fixed", InstagramStrings.barStyleFixed),
                ),
            icon = Vector.lucide("panel-bottom-dashed"),
        )
    val removeSpaceBelow by toggle(default = false, icon = Vector.lucide("panel-bottom-close"))
}

private val navigationTabs =
    listOf(
        Choice("home", InstagramStrings.navigationTabHome),
        Choice("reels", InstagramStrings.navigationTabReels),
        Choice("messages", InstagramStrings.navigationTabMessages),
        Choice("search", InstagramStrings.navigationTabSearch),
        Choice("notifications", InstagramStrings.navigationTabNotifications),
        Choice("create", InstagramStrings.navigationTabCreate),
        Choice("profile", InstagramStrings.navigationTabProfile),
        Choice("none", InstagramStrings.navigationTabNone),
    )
