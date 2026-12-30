// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.shorts

import app.reseam.patch.invoke
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE_PACKAGE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtubecommon.lithoFilter
import app.reseam.patches.youtubecommon.registerLithoFilter
import app.reseam.youtube.settings.ShortsSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.shorts.bindings.ClearScreenButtonFilter

val clearScreenButton = patch(YouTubePatchStrings.clearScreenButton) {
    description(YouTubePatchStrings.clearScreenButtonDescription)
    compatibleWith(YOUTUBE_PACKAGE("21.23.492", "21.40.166", "21.51.370"))
    dependsOn(lithoFilter)
    settings(youTubeSettings, section(YouTubeSettingsPages.Shorts, YouTubeStrings.sectionShorts, ShortsSettings.clearScreenButton))

    execute { registerLithoFilter(ClearScreenButtonFilter) }
}
