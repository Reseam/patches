// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.action
import app.reseam.patch.settings.toggle

object ChatsSettings : SettingsGroup(MessengerStrings) {
    val hidePeopleYouMayKnow by toggle(default = true, icon = Vector.lucide("user-x"))
    val hideFriendRequestCards by toggle(default = false, icon = Vector.lucide("user-plus"))
    val hideSuggestedInSearch by toggle(default = false, icon = Vector.lucide("search-x"))
    val hideStrangersInSearch by toggle(default = false, icon = Vector.lucide("user-search"))
    val hideStoryTray by toggle(default = false, icon = Vector.lucide("circle-dot-dashed"))
    val hideCreateStory by toggle(default = false, icon = Vector.lucide("circle-plus"))
    val hideOnlineStatus by toggle(default = false, icon = Vector.lucide("circle-user-round"))
    val hideInboxTabs by toggle(default = false, icon = Vector.lucide("panel-top-close"))
    val hideRecentReels by toggle(default = false, icon = Vector.lucide("clapperboard"))
    val hideInstants by toggle(default = false, icon = Vector.lucide("camera-off"))
    val hideNewMessageButton by toggle(default = false, icon = Vector.lucide("square-pen"))
    val keepSearchBar by toggle(default = false, icon = Vector.lucide("search"))
    val hideChats by toggle(default = false, icon = Vector.lucide("eye-off"))
    val manageHiddenChats by action(icon = Vector.lucide("list"))
    val selectAllChats by toggle(default = false, icon = Vector.lucide("check-check"))
    val hideCommunityChats by toggle(default = false, icon = Vector.lucide("users-round"))
    val pinMoreChats by toggle(default = false, icon = Vector.lucide("pin"))
    val showTyping by toggle(default = false, icon = Vector.lucide("ellipsis"))
    val hideGrowthPrompts by toggle(default = true, icon = Vector.lucide("sparkles"))
    val previewOnLongPress by toggle(default = false, icon = Vector.lucide("scan-search"))
}
