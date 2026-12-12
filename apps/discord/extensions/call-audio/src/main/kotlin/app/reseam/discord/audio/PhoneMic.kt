// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PhoneMic")

package app.reseam.discord.audio

import android.media.AudioDeviceInfo
import android.media.AudioManager
import app.reseam.discord.settings.DiscordSettings
import app.reseam.runtime.Export

private val BLUETOOTH_HEADSETS = setOf(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLE_HEADSET)

// Android plays to Bluetooth media (A2DP) only outside call mode, and the phone's own microphone is the
// input there. While media output is connected, the call mode Discord asks for waits here.
@Volatile
private var heldCallMode = false

private fun AudioManager.keepsMedia() =
    DiscordSettings.phoneMicWithBluetooth.value &&
        getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }

@Export
fun setMode(audio: AudioManager, mode: Int) {
    heldCallMode = mode == AudioManager.MODE_IN_COMMUNICATION && audio.keepsMedia()
    if (!heldCallMode) audio.mode = mode
}

@Export
fun startBluetoothSco(audio: AudioManager) {
    if (!audio.keepsMedia()) audio.startBluetoothSco()
}

@Export
fun setBluetoothScoOn(audio: AudioManager, on: Boolean) {
    if (!on || !audio.keepsMedia()) audio.isBluetoothScoOn = on
}

@Export
fun setCommunicationDevice(audio: AudioManager, device: AudioDeviceInfo): Boolean {
    val media = audio.keepsMedia()
    if (media && device.type in BLUETOOTH_HEADSETS) {
        if (audio.mode == AudioManager.MODE_IN_COMMUNICATION) {
            audio.mode = AudioManager.MODE_NORMAL
            heldCallMode = true
        }
        return true
    }
    if (heldCallMode && !media) {
        heldCallMode = false
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
    }
    return audio.setCommunicationDevice(device)
}
