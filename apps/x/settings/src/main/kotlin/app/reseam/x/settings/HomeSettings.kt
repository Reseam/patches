// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object HomeSettings : SettingsGroup(XStrings, X_KEYS) {
    val defaultToFollowing by toggle(default = false, icon = Vector.lucide("users"))
    val disableHomeTabSwipe by toggle(default = false, icon = Vector.lucide("move-horizontal"))
    val hideForYouTab by toggle(default = false, icon = Vector.lucide("list-x"))
    val hideFollowingTab by toggle(default = false, icon = Vector.lucide("list-minus"))
    val hideAddTab by toggle(default = false, icon = Vector.lucide("plus"))
    val hideHomeTabs by toggle(default = false, icon = Vector.lucide("panel-top-close"))
    val hideLiveBar by toggle(default = true, icon = Vector.lucide("radio"))
    val hideLiveAvatarRings by toggle(default = false, icon = Vector.lucide("circle-dot"))
    val filterForYouByTopic by toggle(default = false, icon = Vector.lucide("list-filter"))

    val topicSnoozeLength by
        choice(
            default = "1440",
            choices =
                listOf(
                    Choice("1440", XStrings.topicSnoozeLengthDay),
                    Choice("10080", XStrings.topicSnoozeLengthWeek),
                    Choice("43200", XStrings.topicSnoozeLengthMonth),
                    Choice("525600", XStrings.topicSnoozeLengthYear),
                ),
            icon = Vector.lucide("alarm-clock-off"),
        )
}
