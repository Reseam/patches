// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.misc

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.turnSharedLinksIntoYouTubeLinks
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val shareYouTubeLinks = patch(YouTubeMusicPatchStrings.shareYouTubeLinks) {
    description(YouTubeMusicPatchStrings.shareYouTubeLinksDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Advanced, YouTubeMusicStrings.sectionPrivacy, YouTubeMusicSettings.shareYouTubeLinks))

    execute { turnSharedLinksIntoYouTubeLinks(YouTubeMusicSettings.shareYouTubeLinks) }
}
