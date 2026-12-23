// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.misc

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.misc.bindings.KeepPlayingOnAudioInterrupt
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.settings.YouTubeStrings

val keepPlayingOnAudioInterrupt = patch(YouTubePatchStrings.keepPlayingOnAudioInterrupt) {
    description(YouTubePatchStrings.keepPlayingOnAudioInterruptDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Video, YouTubeStrings.sectionAudio, VideoSettings.keepPlayingOnAudioInterrupt))

    execute {
        gate(VideoSettings.keepPlayingOnAudioInterrupt) {
            audioFocusChangeListener.before {
                param(0).assign(KeepPlayingOnAudioInterrupt.onAudioFocusChange(thisObject, param(0)))
            }
        }
    }
}
