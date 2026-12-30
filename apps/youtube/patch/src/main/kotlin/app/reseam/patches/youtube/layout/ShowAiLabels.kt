// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.ailabels.AiLabelsPatchStrings
import app.reseam.patches.ailabels.aiLabelsSupport
import app.reseam.patches.ailabels.aiVideoLabelSettings
import app.reseam.patches.pangram.pangramSupport
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.hookLithoText
import app.reseam.patches.youtube.internal.lithoTextHook
import app.reseam.patches.youtube.internal.mainActivityHook
import app.reseam.patches.youtubecommon.lithoFilter
import app.reseam.patches.youtubecommon.registerLithoFilter
import app.reseam.youtube.ailabels.bindings.VideoLabels
import app.reseam.youtube.ailabels.bindings.VideoLabelsFilter
import app.reseam.youtube.settings.YouTubeStrings

val showAiLabels = patch(AiLabelsPatchStrings.showAiLabels) {
    description(YouTubePatchStrings.showAiLabelsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(lithoFilter, lithoTextHook, mainActivityHook)
    settings(
        youTubeSettings,
        section(YouTubeSettingsPages.Video, YouTubeStrings.sectionAiLabels, *aiVideoLabelSettings.toTypedArray()),
    )

    execute {
        aiLabelsSupport()
        pangramSupport()
        registerLithoFilter(VideoLabelsFilter)
        hookLithoText(VideoLabels.titleText)
    }
}
