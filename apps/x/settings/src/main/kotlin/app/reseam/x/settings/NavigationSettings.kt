// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object NavigationSettings : SettingsGroup(XStrings, X_KEYS) {
    val phoneLayout by toggle(default = false, icon = Vector.lucide("smartphone"))
    val glassNavigationBar by toggle(default = false, icon = Vector.lucide("panel-bottom"))
    val firstTab by choice(default = "home", choices = navigationTabs, icon = Vector.lucide("panel-bottom"))
    val secondTab by choice(default = "explore", choices = navigationTabs, icon = Vector.lucide("panel-bottom"))
    val thirdTab by choice(default = "grok", choices = navigationTabs, icon = Vector.lucide("panel-bottom"))
    val fourthTab by choice(default = "notifications", choices = navigationTabs, icon = Vector.lucide("panel-bottom"))
    val fifthTab by choice(default = "dm", choices = navigationTabs, icon = Vector.lucide("panel-bottom"))
    val disableHomeLongPress by toggle(default = false, icon = Vector.lucide("house"))
    val disableExploreLongPress by toggle(default = false, icon = Vector.lucide("search"))
    val disableMessagesLongPress by toggle(default = false, icon = Vector.lucide("message-circle"))
}

private val navigationTabs =
    listOf(
        Choice("home", XStrings.navigationTabHome),
        Choice("explore", XStrings.navigationTabExplore),
        Choice("grok", XStrings.navigationTabGrok),
        Choice("notifications", XStrings.navigationTabNotifications),
        Choice("dm", XStrings.navigationTabMessages),
        Choice("communities", XStrings.navigationTabCommunities),
        Choice("spaces", XStrings.navigationTabSpaces),
        Choice("bookmarks", XStrings.navigationTabBookmarks),
        Choice("profile", XStrings.navigationTabProfile),
        Choice("settings", XStrings.navigationTabSettings),
        Choice("none", XStrings.navigationTabNone),
    )
