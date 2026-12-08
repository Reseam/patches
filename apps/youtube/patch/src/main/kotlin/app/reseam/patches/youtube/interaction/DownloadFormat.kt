// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtubespoof.chooseDownloadFormat
import app.reseam.savetodevice.settings.SaveToDeviceStrings
import app.reseam.youtube.settings.DownloadSettings

val downloadFormat = patch(YouTubePatchStrings.downloadFormat) {
    description(YouTubePatchStrings.downloadFormatDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings, unlockDownloads)
    settings(
        youTubeSettings,
        section(YouTubeSettingsPages.Downloads, SaveToDeviceStrings.sectionSaveToDevice, DownloadSettings.downloadFormat),
    )

    execute { chooseDownloadFormat(DownloadSettings.downloadFormat) }
}
