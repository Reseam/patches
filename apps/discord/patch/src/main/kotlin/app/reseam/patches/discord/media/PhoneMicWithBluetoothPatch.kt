// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.media

import app.reseam.discord.audio.bindings.PhoneMic
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings

private const val AUDIO_MANAGER = "android.media.AudioManager"

// Both clients route call audio through Android's AudioManager from Java, so one redirect covers them.
val phoneMicWithBluetooth = patch(DiscordPatchStrings.phoneMicWithBluetooth) {
    description(DiscordPatchStrings.phoneMicWithBluetoothDescription)
    compatibleWith(DISCORD)
    settings(discordSettings, section(DiscordStrings.sectionMedia, DiscordSettings.phoneMicWithBluetooth))

    execute {
        val modes = bytecode.redirectCalls(AUDIO_MANAGER, "setMode", PhoneMic.setMode)
        val devices = bytecode.redirectCalls(AUDIO_MANAGER, "setCommunicationDevice", PhoneMic.setCommunicationDevice)
        val sco = bytecode.redirectCalls(AUDIO_MANAGER, "startBluetoothSco", PhoneMic.startBluetoothSco) +
            bytecode.redirectCalls(AUDIO_MANAGER, "setBluetoothScoOn", PhoneMic.setBluetoothScoOn)
        check(modes > 0 && devices > 0) { "No call audio routing found" }
        log.info("Redirected $modes mode, $devices device and $sco Bluetooth SCO calls")
    }
}
