// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.captionTracksHook
import app.reseam.patches.youtube.internal.playerControls
import app.reseam.patches.youtube.internal.registerPlayerControlIcon
import app.reseam.patches.youtube.internal.registerPlayerControlInitializer
import app.reseam.patches.youtube.internal.registerPlayerControlLayout
import app.reseam.patches.youtube.internal.videoPlaybackStateHook
import app.reseam.youtube.playerui.bindings.Transcript
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.settings.YouTubeStrings

val copyTranscript = patch(YouTubePatchStrings.copyTranscript) {
    description(YouTubePatchStrings.copyTranscriptDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings, videoPlaybackStateHook, playerControls, captionTracksHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Controls, YouTubeStrings.sectionPlayerButtons, PlayerControlsSettings.transcript))

    execute {
        resources.addId("reseam_transcript_button")
        registerPlayerControlIcon("reseam_transcript", "/buttons/reseam_transcript.xml", "/buttons/bold/reseam_transcript.xml")
        registerPlayerControlLayout("/buttons/transcript.xml", "/buttons/bold/transcript.xml", "reseam_transcript_button", position = 7)
        registerPlayerControlInitializer(Transcript.initialize)
    }
}
