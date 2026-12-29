// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object FeedSettings : SettingsGroup(InstagramStrings) {
    val hideAds by toggle(default = true, icon = Vector.lucide("megaphone-off"))
    val followingOnly by toggle(default = false, icon = Vector.lucide("users"))
    val hideSuggestedAccounts by toggle(default = true, icon = Vector.lucide("user-plus"))
    val hideThreadsUnits by toggle(default = true, icon = Vector.lucide("list-x"))
    val hideShoppingUnits by toggle(default = true, icon = Vector.lucide("shopping-bag"))
    val hideMuseUnits by toggle(default = true, icon = Vector.lucide("sparkles"))
    val hideSuggestedReels by toggle(default = true, icon = Vector.lucide("clapperboard"))
    val hideLiveVideos by toggle(default = false, icon = Vector.lucide("radio"))
    val likedPostsFeed by toggle(default = true, icon = Vector.lucide("heart"))

    val homePostLimit by
        choice(
            default = "off",
            choices =
                listOf(
                    Choice("off", InstagramStrings.homePostLimitOff),
                    Choice("20", InstagramStrings.homePostLimit20),
                    Choice("50", InstagramStrings.homePostLimit50),
                    Choice("100", InstagramStrings.homePostLimit100),
                ),
            icon = Vector.lucide("list-end"),
        )
}
