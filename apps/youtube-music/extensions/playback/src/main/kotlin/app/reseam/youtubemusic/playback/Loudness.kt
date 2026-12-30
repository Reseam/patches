// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Loudness")

package app.reseam.youtubemusic.playback

import android.media.AudioTrack
import app.reseam.runtime.Export
import app.reseam.youtube.audio.VolumeBoost
import app.reseam.youtubemusic.settings.YouTubeMusicSettings

@Export
fun follow(track: AudioTrack) {
    VolumeBoost.attach(track.audioSessionId)
    VolumeBoost.gain = (YouTubeMusicSettings.volumeBoost.value.toFloatOrNull() ?: 0f) / 100
}
