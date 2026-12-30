// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.color
import app.reseam.patch.settings.toggle

object ChatSettings : SettingsGroup(FacebookStrings) {
    val hideActiveNow by toggle(default = false, icon = Vector.lucide("users"))
    val hideBanners by toggle(default = false, icon = Vector.lucide("panel-top-close"))
    val hideGetMessenger by toggle(default = true, icon = Vector.lucide("message-circle-off"))
    val openInMessenger by toggle(default = false, icon = Vector.lucide("message-circle"))
    val originalPhotos by toggle(default = false, icon = Vector.lucide("image-up"), takesEffect = TakesEffect.IMMEDIATELY)
    val originalVideos by toggle(default = false, icon = Vector.lucide("video"), takesEffect = TakesEffect.IMMEDIATELY)
    val chatBackground by
        choice(
            default = "facebook",
            choices = listOf(
                Choice("facebook", FacebookStrings.chatBackgroundFacebook),
                Choice("custom", FacebookStrings.chatBackgroundCustom),
            ),
            icon = Vector.lucide("paint-bucket"),
        )
    val customChatBackground by color(default = 0xFF101418, icon = Vector.lucide("pipette"))
}
