// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.video

import app.reseam.patch.appEntry
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.misc.spoofVideoStreams
import app.reseam.patches.youtubecast.castWithoutAdsFor
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.video.bindings.FeedPreviews
import app.reseam.youtubecast.settings.CastSettings

val castWithoutAds = castWithoutAdsFor(
    YOUTUBE,
    youTubeSettings,
    section(YouTubeSettingsPages.Player, YouTubeStrings.sectionCasting, CastSettings.castWithoutAds),
    spoofVideoStreams,
) {
    appEntry { FeedPreviews.ignore() }
}
