// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtubecommon.skipViewerDiscretionDialog
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.settings.YouTubeStrings

val removeViewerDiscretionDialog = patch(YouTubePatchStrings.removeViewerDiscretionDialog) {
    description(YouTubePatchStrings.removeViewerDiscretionDialogDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Video, YouTubeStrings.sectionAgeRestriction, VideoSettings.removeViewerDiscretionDialog))

    execute { skipViewerDiscretionDialog(VideoSettings.removeViewerDiscretionDialog) }
}
