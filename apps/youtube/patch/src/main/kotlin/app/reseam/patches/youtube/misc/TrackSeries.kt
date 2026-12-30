// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.misc

import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.MENU
import app.reseam.patches.youtube.internal.browsePageHook
import app.reseam.patches.youtube.internal.commandRouter
import app.reseam.patches.youtube.internal.createPageMenu
import app.reseam.patches.youtube.internal.mainActivityHook
import app.reseam.patches.youtube.internal.playerTypeHook
import app.reseam.patches.youtubecommon.playingVideo
import app.reseam.youtube.series.bindings.FollowedSeries
import app.reseam.youtube.series.bindings.SeriesMenu
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.video.bindings.FeedPreviews

val trackSeries = patch(YouTubePatchStrings.trackSeries) {
    description(YouTubePatchStrings.trackSeriesDescription)
    compatibleWith(YOUTUBE)
    dependsOn(browsePageHook, commandRouter, mainActivityHook, playerTypeHook, playingVideo)
    settings(youTubeSettings, section(YouTubeSettingsPages.Video, YouTubeStrings.sectionSeries, VideoSettings.seriesTracker))

    execute {
        createPageMenu.after { SeriesMenu.addToPageMenu(paramOfType(MENU)) }
        appEntry {
            FeedPreviews.ignore()
            FollowedSeries.track()
        }
    }
}
