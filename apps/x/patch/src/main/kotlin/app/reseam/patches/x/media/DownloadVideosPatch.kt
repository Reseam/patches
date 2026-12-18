// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.forceFlagWhen
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.disableFeatureSwitches
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.premium.unlockPremium
import app.reseam.x.settings.MediaSettings
import app.reseam.x.settings.XStrings

// Download Video itself is behind the Premium tier check that Unlock Premium passes.
val downloadVideos = patch(XPatchStrings.downloadVideos) {
    description(XPatchStrings.downloadVideosDescription)
    compatibleWith(X)
    dependsOn(unlockPremium, featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionMedia, MediaSettings.downloadAnyVideo, MediaSettings.downloadWithoutWatermark))

    execute {
        // The menu offers Download Video only when the media model's flag is set.
        forceFlagWhen(", isDownloadable=", MediaSettings.downloadAnyVideo, true)
        // With the switch off every download entry point skips the watermarking downloader.
        disableFeatureSwitches(MediaSettings.downloadWithoutWatermark, "subscriptions_watermarked_video_download_enabled")
    }
}
