// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("KeepFullVolume")

package app.reseam.youtubemusic.playback

import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import app.reseam.runtime.Export
import app.reseam.youtubemusic.settings.YouTubeMusicSettings

// Android lowers a player's volume itself unless the request says the player handles it.
@Export
fun pauseWhenDucked(builder: AudioFocusRequest.Builder, pause: Boolean): AudioFocusRequest.Builder =
    builder.setWillPauseWhenDucked(pause || YouTubeMusicSettings.keepFullVolume.value)

@Export
fun focusListener(
    builder: AudioFocusRequest.Builder,
    listener: AudioManager.OnAudioFocusChangeListener,
    handler: Handler,
): AudioFocusRequest.Builder {
    if (!YouTubeMusicSettings.keepFullVolume.value) return builder.setOnAudioFocusChangeListener(listener, handler)
    return builder.setOnAudioFocusChangeListener(
        { change -> if (change != AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) listener.onAudioFocusChange(change) },
        handler,
    )
}
