// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.downloads

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.patches.youtubespoof.chooseDownloadFormat
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val downloadFormat = patch(YouTubeMusicPatchStrings.downloadFormat) {
    description(YouTubeMusicPatchStrings.downloadFormatDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(unlockDownloads)
    settings(
        youTubeMusicSettings,
        section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionDownloads, YouTubeMusicSettings.downloadFormat),
    )

    execute { chooseDownloadFormat(YouTubeMusicSettings.downloadFormat) }
}
