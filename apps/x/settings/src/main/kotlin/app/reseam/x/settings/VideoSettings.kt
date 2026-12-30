// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object VideoSettings : SettingsGroup(XStrings, X_KEYS) {
    val alwaysShowVideoTime by toggle(default = false, icon = Vector.lucide("timer"))
    val disableVideoFeed by toggle(default = false, icon = Vector.lucide("list-video"))
    val stopVideosAtEnd by toggle(default = false, icon = Vector.lucide("circle-stop"))
    val keepVideoOverlayHidden by toggle(default = false, icon = Vector.lucide("eye-off"))
    val hideSystemBars by toggle(default = false, icon = Vector.lucide("maximize"))
    val centerFullScreenVideos by toggle(default = false, icon = Vector.lucide("align-center-vertical"))
    val fitFullScreenVideos by toggle(default = false, icon = Vector.lucide("shrink"))
    val playVideosDuringCalls by toggle(default = false, icon = Vector.lucide("phone-call"))
    val notInterestedButton by toggle(default = false, icon = Vector.lucide("thumbs-down"))

    val doubleTapSeek by
        choice(
            default = "10",
            choices =
                listOf(
                    Choice("3", XStrings.doubleTapSeek3),
                    Choice("5", XStrings.doubleTapSeek5),
                    Choice("10", XStrings.doubleTapSeek10),
                    Choice("15", XStrings.doubleTapSeek15),
                    Choice("30", XStrings.doubleTapSeek30),
                ),
            icon = Vector.lucide("fast-forward"),
        )
}
