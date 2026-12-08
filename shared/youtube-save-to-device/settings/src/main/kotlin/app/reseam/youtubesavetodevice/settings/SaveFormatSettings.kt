// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubesavetodevice.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.choice

// The prefix of the group these settings shipped in, so the choice users made is kept.
object SaveFormatSettings : SettingsGroup(YouTubeSaveToDeviceStrings, "save_to_device_settings") {
    val saveAs by
        choice(
            default = "original",
            choices =
                listOf(
                    Choice("original", YouTubeSaveToDeviceStrings.saveAsOriginal),
                    Choice("mp3", YouTubeSaveToDeviceStrings.saveAsMp3),
                ),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
}
