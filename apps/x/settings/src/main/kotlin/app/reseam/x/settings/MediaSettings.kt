// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.folder
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object MediaSettings : SettingsGroup(XStrings, X_KEYS) {
    val downloadAnyVideo by toggle(default = true, icon = Vector.lucide("download"))
    val downloadWithoutWatermark by toggle(default = true, icon = Vector.lucide("droplet-off"))

    val downloadFolder by
        folder(
            default = "X",
            icon = Vector.lucide("folder-open"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )

    val downloadFileName by
        text(
            default = "{username}_{post_id}_{n}",
            icon = Vector.lucide("file-pen"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )

    val gifFormat by
        choice(
            default = "mp4",
            choices = listOf(Choice("mp4", XStrings.gifFormatMp4), Choice("gif", XStrings.gifFormatGif)),
            icon = Vector.lucide("image-play"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )

    val saveAllMedia by
        toggle(
            default = true,
            icon = Vector.lucide("images"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val downloadButton by toggle(default = true, icon = Vector.lucide("download"))
    val continueThreadMedia by toggle(default = true, icon = Vector.lucide("gallery-horizontal-end"))
    val showSensitiveMedia by toggle(default = false, icon = Vector.lucide("eye"))
    val blurSensitiveMedia by toggle(default = false, icon = Vector.lucide("eye-closed"))
    val hideMediaMenuPost by toggle(default = false, icon = Vector.lucide("square-pen"))
    val hideMediaMenuOfflineVideos by toggle(default = false, icon = Vector.lucide("cloud-off"))
    val hideMediaMenuGrok by toggle(default = false, icon = Vector.lucide("sparkles"))

    val photoPicker by
        choice(
            default = "x",
            choices =
                listOf(
                    Choice("x", XStrings.photoPickerX),
                    Choice("true", XStrings.photoPickerGallery),
                    Choice("false", XStrings.photoPickerPhone),
                ),
            icon = Vector.lucide("images"),
        )
}
