// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("KeepPlayingOnAudioInterrupt")

package app.reseam.youtube.misc

import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.debug
import java.lang.ref.WeakReference

private val callModes =
    setOf(AudioManager.MODE_RINGTONE, AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION)
private var focusListener = WeakReference<AudioManager.OnAudioFocusChangeListener>(null)
private var inCall = false

// Without the focus it lost, YouTube is not told about a later call; the audio mode always is.
private val audioManager by lazy {
    val context = YouTubeContext.applicationContext
    context.getSystemService(AudioManager::class.java).also {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            it.addOnModeChangedListener(context.mainExecutor, ::audioModeChanged)
        } else {
            it.registerAudioPlaybackCallback(
                object : AudioManager.AudioPlaybackCallback() {
                    override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>) =
                        audioModeChanged(it.mode)
                },
                null,
            )
        }
    }
}

/** What the listener acts on instead: a loss to another app becomes no change, a loss to a call stays. */
@Export
fun onAudioFocusChange(listener: AudioManager.OnAudioFocusChangeListener, focusChange: Int): Int {
    focusListener = WeakReference(listener)
    inCall = audioManager.mode in callModes
    if (focusChange > 0 || inCall) return focusChange
    Logger.debug { "Playing on after audio focus change $focusChange" }
    return AudioManager.AUDIOFOCUS_NONE
}

private fun audioModeChanged(mode: Int) {
    if ((mode in callModes) == inCall) return
    focusListener.get()?.onAudioFocusChange(
        if (inCall) AudioManager.AUDIOFOCUS_GAIN else AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
    )
}
