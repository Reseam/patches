// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubesavetodevice.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.folder
import app.reseam.patch.settings.toggle

object SaveToDeviceSettings : SettingsGroup(SaveToDeviceStrings) {
    val saveFolder by folder(default = "", takesEffect = TakesEffect.IMMEDIATELY)
    val saveAs by
        choice(
            default = "original",
            choices = listOf(Choice("original", SaveToDeviceStrings.saveAsOriginal), Choice("mp3", SaveToDeviceStrings.saveAsMp3)),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val saveNewDownloads by toggle(default = false, takesEffect = TakesEffect.IMMEDIATELY)
}
