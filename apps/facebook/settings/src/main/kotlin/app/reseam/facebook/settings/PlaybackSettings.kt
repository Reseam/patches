// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object PlaybackSettings : SettingsGroup(FacebookStrings) {
    val defaultQuality by
        choice(
            default = "default",
            choices = listOf(
                Choice("default", FacebookStrings.qualityDefault),
                Choice("highest", FacebookStrings.qualityHighest),
                Choice("1080p", FacebookStrings.quality1080),
                Choice("720p", FacebookStrings.quality720),
                Choice("480p", FacebookStrings.quality480),
                Choice("360p", FacebookStrings.quality360),
                Choice("lowest", FacebookStrings.qualityLowest),
            ),
            icon = Vector.lucide("monitor-play"),
        )
    val disableVideoAutoplay by toggle(default = false, icon = Vector.lucide("circle-pause"))
    val keepMuted by toggle(default = false, icon = Vector.lucide("volume-x"))
    val rememberSpeed by toggle(default = true, icon = Vector.lucide("gauge"))
    val disableDoubleTapLike by toggle(default = false, icon = Vector.lucide("heart-off"))
    val disableHdr by toggle(default = false, icon = Vector.lucide("sun-dim"))
    val holdFor2x by toggle(default = true, icon = Vector.lucide("fast-forward"), takesEffect = TakesEffect.IMMEDIATELY)
    val backgroundPlayback by toggle(default = false, icon = Vector.lucide("headphones"))
    val pictureInPicture by toggle(default = false, icon = Vector.lucide("picture-in-picture-2"))
    val videoBuffer by
        choice(
            default = "default",
            choices = listOf(
                Choice("default", FacebookStrings.bufferDefault),
                Choice("low", FacebookStrings.bufferLow),
                Choice("medium", FacebookStrings.bufferMedium),
                Choice("maximum", FacebookStrings.bufferMaximum),
            ),
            icon = Vector.lucide("hourglass"),
        )
}
