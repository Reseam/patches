// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.folder
import app.reseam.patch.settings.toggle

object DownloadSettings : SettingsGroup(InstagramStrings) {
    val folder by
        folder(
            default = "ReseamInsta",
            icon = Vector.lucide("folder-open"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val subfolderPerProfile by
        toggle(
            default = false,
            icon = Vector.lucide("folder-tree"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val showToast by
        toggle(
            default = true,
            icon = Vector.lucide("bell"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val feedButton by toggle(default = true, icon = Vector.lucide("download"))
    val copyMediaLink by toggle(default = true, icon = Vector.lucide("link"), takesEffect = TakesEffect.IMMEDIATELY)
    val visualMessages by toggle(default = true, icon = Vector.lucide("eye"), takesEffect = TakesEffect.IMMEDIATELY)
}
