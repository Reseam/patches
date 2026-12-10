// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.playback.bindings.KeepFullVolume
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private const val FOCUS_REQUEST_BUILDER = "android.media.AudioFocusRequest\$Builder"

val keepFullVolume = patch(YouTubeMusicPatchStrings.keepFullVolume) {
    description(YouTubeMusicPatchStrings.keepFullVolumeDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionAudio, YouTubeMusicSettings.keepFullVolume))

    execute {
        bytecode.redirectCalls(FOCUS_REQUEST_BUILDER, "setWillPauseWhenDucked", KeepFullVolume.pauseWhenDucked)
        bytecode.redirectCalls(FOCUS_REQUEST_BUILDER, "setOnAudioFocusChangeListener", KeepFullVolume.focusListener)
    }
}
