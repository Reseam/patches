// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.before
import app.reseam.patch.invoke
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE_PACKAGE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.playerui.bindings.WordCaptions
import app.reseam.youtube.settings.PlayerOverlaySettings
import app.reseam.youtube.settings.YouTubeStrings

val wordCaptions = patch(YouTubePatchStrings.wordCaptions) {
    description(YouTubePatchStrings.wordCaptionsDescription)
    // Earlier releases still get the time of each word.
    compatibleWith(YOUTUBE_PACKAGE("21.23.492", "21.40.166", "21.51.370"))
    settings(youTubeSettings, section(YouTubeSettingsPages.Overlay, YouTubeStrings.sectionPlayerOverlay, PlayerOverlaySettings.wordCaptions))

    execute {
        gate(PlayerOverlaySettings.wordCaptions) {
            httpRequest.before { WordCaptions.fetchWords(param(0).field(requestUrl)) }
            cronetResponse.before { param(1).assign(WordCaptions.withWords(param(0), param(1))) }
        }
    }
}
