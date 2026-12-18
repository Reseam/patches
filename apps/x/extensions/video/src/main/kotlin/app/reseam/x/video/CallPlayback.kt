// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CallPlayback")

package app.reseam.x.video

import android.app.Application
import android.media.AudioManager
import app.reseam.runtime.Export

private lateinit var audio: AudioManager

@Export
fun init(application: Application) {
    audio = application.getSystemService(AudioManager::class.java)
}

/** Whether a phone or app call is on. A ringing phone still pauses videos. */
@Export fun inCall(): Boolean = audio.mode == AudioManager.MODE_IN_CALL || audio.mode == AudioManager.MODE_IN_COMMUNICATION
