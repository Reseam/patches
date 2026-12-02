// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object CommentSettings : SettingsGroup(FacebookStrings) {
    val defaultSort by
        choice(
            default = "default",
            choices = listOf(
                Choice("default", FacebookStrings.sortDefault),
                Choice("most_relevant", FacebookStrings.sortMostRelevant),
                Choice("newest", FacebookStrings.sortNewest),
                Choice("all", FacebookStrings.sortAll),
            ),
            icon = Vector.lucide("arrow-down-wide-narrow"),
        )
    val sheetHeight by
        choice(
            default = "default",
            choices = listOf(
                Choice("default", FacebookStrings.heightDefault),
                Choice("full", FacebookStrings.heightFull),
                Choice("half", FacebookStrings.heightHalf),
            ),
            icon = Vector.lucide("panel-bottom-open"),
        )
    val hideBadges by toggle(default = false, icon = Vector.lucide("award"))
    val hideDownvotes by toggle(default = false, icon = Vector.lucide("thumbs-down"))
    val hideRelatedContent by toggle(default = false, icon = Vector.lucide("users-round"))
    val hideStars by toggle(default = false, icon = Vector.lucide("star-off"))
}
