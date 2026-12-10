// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.playback.bindings.PauseOnMute
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val pauseOnMute = patch(YouTubeMusicPatchStrings.pauseOnMute) {
    description(YouTubeMusicPatchStrings.pauseOnMuteDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionAudio, YouTubeMusicSettings.pauseOnMute))

    execute {
        gate(YouTubeMusicSettings.pauseOnMute) {
            playerFocusRequest.after { PauseOnMute.watch(param(0)) }
        }
    }
}

// The player builds more than one listener; only the one in its focus request is registered.
private val playerFocusRequest = method("playerFocusRequest") {
    flags(AccessFlags.CONSTRUCTOR)
    params("android.media.AudioManager\$OnAudioFocusChangeListener", "android.os.Handler", "androidx.media.AudioAttributesCompat", Type.Boolean)
}
