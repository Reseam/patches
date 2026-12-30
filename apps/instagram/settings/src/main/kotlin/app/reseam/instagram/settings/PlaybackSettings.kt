// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object PlaybackSettings : SettingsGroup(InstagramStrings) {
    val disableVideoAutoplay by toggle(default = false, icon = Vector.lucide("circle-pause"))
    val muteCarouselMusic by toggle(default = false, icon = Vector.lucide("volume-x"))
    val disableReelsSwiping by toggle(default = false, icon = Vector.lucide("gallery-vertical-end"))
    val swipeInReelsTab by toggle(default = false, icon = Vector.lucide("clapperboard"))
    val fullScreenReels by toggle(default = false, icon = Vector.lucide("maximize"))
    val sortReelsByViews by toggle(default = false, icon = Vector.lucide("arrow-down-wide-narrow"))
    val openReelsOnFollowing by toggle(default = false, icon = Vector.lucide("user-check"))
    val seekBarOnEveryReel by toggle(default = true, icon = Vector.lucide("sliders-horizontal"))
    val chatReelsOnly by toggle(default = false, icon = Vector.lucide("message-circle"), takesEffect = TakesEffect.IMMEDIATELY)
    val reelsAge by
        choice(
            default = "off",
            choices =
                listOf(
                    Choice("off", InstagramStrings.reelsAgeOff),
                    Choice("7", InstagramStrings.reelsAgeWeek),
                    Choice("30", InstagramStrings.reelsAgeMonth),
                    Choice("182", InstagramStrings.reelsAgeHalfYear),
                    Choice("365", InstagramStrings.reelsAgeYear),
                ),
            icon = Vector.lucide("calendar-clock"),
        )
    val pinPeople by action(icon = Vector.lucide("pin"))
    val pinnedPeople by text(default = "", takesEffect = TakesEffect.IMMEDIATELY)
}
