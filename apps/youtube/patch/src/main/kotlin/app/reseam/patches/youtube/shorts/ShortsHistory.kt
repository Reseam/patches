// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.shorts

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.settings.ShortsSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.shorts.bindings.ShortsHistory

val shortsHistory = patch(YouTubePatchStrings.shortsHistory) {
    description(YouTubePatchStrings.shortsHistoryDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings)
    settings(youTubeSettings, section(YouTubeSettingsPages.Shorts, YouTubeStrings.sectionShorts, ShortsSettings.keepShortsOutOfHistory))

    execute {
        gate(ShortsSettings.keepShortsOutOfHistory) {
            sendWatchReport.before { whenTrue(ShortsHistory.isShortsReport(param(0))) { returnVoid() } }
        }
    }
}

/** Tells YouTube that a video started, and how much of it was watched. The watch history is made from these. */
private val sendWatchReport = method("send watch report") {
    stringsStartingWith("Final ping for playback ")
    returns(Type.Void)
}
