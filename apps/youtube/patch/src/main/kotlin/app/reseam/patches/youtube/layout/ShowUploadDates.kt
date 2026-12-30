// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtubecommon.lithoFilter
import app.reseam.patches.youtubecommon.registerLithoFilter
import app.reseam.youtube.misc.bindings.UploadDatesFilter
import app.reseam.youtube.settings.FeedSettings
import app.reseam.youtube.settings.YouTubeStrings

val showUploadDates = patch(YouTubePatchStrings.showUploadDates) {
    description(YouTubePatchStrings.showUploadDatesDescription)
    compatibleWith(YOUTUBE)
    dependsOn(lithoFilter)
    settings(youTubeSettings, section(YouTubeSettingsPages.Feed, YouTubeStrings.sectionFeed, FeedSettings.uploadDates))

    execute { registerLithoFilter(UploadDatesFilter) }
}
