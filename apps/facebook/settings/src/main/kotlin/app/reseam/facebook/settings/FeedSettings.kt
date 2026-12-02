// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object FeedSettings : SettingsGroup(FacebookStrings) {
    val hideSuggestedPosts by toggle(default = true, icon = Vector.lucide("sparkles"))
    val hidePeopleYouMayKnow by toggle(default = true, icon = Vector.lucide("user-plus"))
    val hideSuggestedGroups by toggle(default = true, icon = Vector.lucide("users"))
    val hideSuggestedPages by toggle(default = true, icon = Vector.lucide("flag"))
    val hidePromotions by toggle(default = true, icon = Vector.lucide("badge-percent"))
    val hideSurveys by toggle(default = true, icon = Vector.lucide("clipboard-list"))
    val hideMemories by toggle(default = false, icon = Vector.lucide("calendar-heart"))
    val hideFriendRequests by toggle(default = false, icon = Vector.lucide("user-check"))
    val hideReels by toggle(default = false, icon = Vector.lucide("clapperboard"))
    val hideStoryTray by toggle(default = false, icon = Vector.lucide("circle-off"))
    val hideStoriesInFeed by toggle(default = false, icon = Vector.lucide("rows-3"))
    val hideComposer by toggle(default = false, icon = Vector.lucide("square-pen"))
    val hidePostPrompts by toggle(default = true, icon = Vector.lucide("message-square-x"))
    val hideAddFriend by toggle(default = false, icon = Vector.lucide("user-plus"))
    val keepPlace by
        choice(
            default = "off",
            choices = listOf(
                Choice("off", FacebookStrings.keepPlaceOff),
                Choice("short", FacebookStrings.keepPlaceShort),
                Choice("always", FacebookStrings.keepPlaceAlways),
            ),
            icon = Vector.lucide("refresh-cw-off"),
        )
    val backLeavesHome by toggle(default = false, icon = Vector.lucide("undo-2"))
}
