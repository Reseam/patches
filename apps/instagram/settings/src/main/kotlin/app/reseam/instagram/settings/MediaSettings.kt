// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object MediaSettings : SettingsGroup(InstagramStrings) {
    val maxResolution by toggle(default = true, icon = Vector.lucide("image"))
    val originalQuality by toggle(default = false, icon = Vector.lucide("image-up"))
    val bestUploadQuality by toggle(default = true, icon = Vector.lucide("upload"))
    val instantsFromGallery by toggle(default = true, icon = Vector.lucide("images"), takesEffect = TakesEffect.IMMEDIATELY)
    val disableHdr by toggle(default = false, icon = Vector.lucide("sun-dim"))
}
