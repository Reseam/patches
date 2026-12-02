// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object NavigationSettings : SettingsGroup(MessengerStrings) {
    val hidePeopleTab by toggle(default = false, icon = Vector.lucide("users"))
    val hideStoriesTab by toggle(default = false, icon = Vector.lucide("circle-play"))
    val hideNotificationsTab by toggle(default = false, icon = Vector.lucide("bell"))
    val showPeopleTab by toggle(default = false, icon = Vector.lucide("users"))
    val showMenuTab by toggle(default = false, icon = Vector.lucide("menu"))
    val showSettingsTab by toggle(default = false, icon = Vector.lucide("circle-user"))
    val showInstantsTab by toggle(default = false, icon = Vector.lucide("camera"))
    val hideTabBadges by toggle(default = false, icon = Vector.lucide("badge"))
    val keepChatsBadge by toggle(default = true, icon = Vector.lucide("message-circle"))
    val keepPeopleBadge by toggle(default = false, icon = Vector.lucide("users"))
    val keepNotificationsBadge by toggle(default = false, icon = Vector.lucide("bell"))
    val keepMenuBadge by toggle(default = false, icon = Vector.lucide("menu"))
    val hideReelsBadge by toggle(default = false, icon = Vector.lucide("clapperboard"))
    val hideTabLabels by toggle(default = false, icon = Vector.lucide("type"))
    val floatingTabBar by toggle(default = false, icon = Vector.lucide("panel-bottom"))
    val hideTabBarOnScroll by toggle(default = false, icon = Vector.lucide("panel-bottom-close"))
    val hideFacebookShortcuts by toggle(default = false, icon = Vector.lucide("square-arrow-out-up-right"))
    val keepProfileButton by toggle(default = true, icon = Vector.lucide("user-round"))
    val hideChatMoments by toggle(default = false, icon = Vector.lucide("images"))
}
