// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.folder
import app.reseam.patch.settings.toggle

object InteractionSettings : SettingsGroup(InstagramStrings) {
    val disableDoubleTapLike by toggle(default = false, icon = Vector.lucide("heart-off"))
    val longerSearchHistory by toggle(default = true, icon = Vector.lucide("rotate-ccw-clock"), takesEffect = TakesEffect.IMMEDIATELY)
    val keepChatPosition by toggle(default = true, icon = Vector.lucide("arrow-down-to-line"))
    val emojiFolder by folder(default = "", icon = Vector.lucide("face-slightly-smiling"), takesEffect = TakesEffect.IMMEDIATELY)

    val likeAnimation by
        choice(
            default = "default",
            choices = likeAnimations,
            icon = Vector.lucide("heart"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
