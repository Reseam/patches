// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PauseOnMute")

package app.reseam.youtubemusic.playback

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.audio.AudioTracks
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.debug

private const val VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"

private var focusListener: AudioManager.OnAudioFocusChangeListener? = null
private var muted = false

// Muting is told to the player as a short audio focus loss, so it pauses and resumes the way it
// does around a phone call: only what was playing starts again.
@Export
fun watch(listener: AudioManager.OnAudioFocusChangeListener) {
    if (focusListener == null) {
        val context = YouTubeContext.applicationContext
        context.registerReceiver(VolumeReceiver(), IntentFilter(VOLUME_CHANGED), Context.RECEIVER_NOT_EXPORTED)
    }
    focusListener = listener
}

private class VolumeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // The sound comes from another device.
        if (AudioTracks.silent) return
        val audio = context.getSystemService(AudioManager::class.java)
        val nowMuted =
            audio.isStreamMute(AudioManager.STREAM_MUSIC) || audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
        if (nowMuted == muted) return
        muted = nowMuted
        Logger.debug { if (muted) "Media volume muted, pausing" else "Media volume raised, resuming" }
        focusListener?.onAudioFocusChange(if (muted) AudioManager.AUDIOFOCUS_LOSS_TRANSIENT else AudioManager.AUDIOFOCUS_GAIN)
    }
}
