// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.settings.section
import app.reseam.patches.youtubecast.castWithoutAdsFor
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.patches.youtubemusic.misc.spoofVideoStreams
import app.reseam.youtubecast.settings.CastSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val castWithoutAds = castWithoutAdsFor(
    YOUTUBE_MUSIC,
    youTubeMusicSettings,
    section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionCasting, CastSettings.castWithoutAds),
    spoofVideoStreams,
)
