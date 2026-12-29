// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object StorySettings : SettingsGroup(InstagramStrings) {
    val disableAutoAdvance by toggle(default = false, icon = Vector.lucide("skip-forward"))
    val hideSuggestedUsers by toggle(default = true, icon = Vector.lucide("user-x"))
    val hideStoryTray by toggle(default = false, icon = Vector.lucide("circle-off"))

    val ringSize by
        choice(
            default = "100",
            choices =
                listOf(
                    Choice("80", InstagramStrings.ringSizeSmall),
                    Choice("100", InstagramStrings.ringSizeDefault),
                    Choice("120", InstagramStrings.ringSizeLarge),
                    Choice("140", InstagramStrings.ringSizeExtraLarge),
                ),
            icon = Vector.lucide("circle-dashed"),
        )
}
