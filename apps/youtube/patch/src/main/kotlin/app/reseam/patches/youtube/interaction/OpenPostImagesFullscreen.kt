// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.before
import app.reseam.patch.invoke
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.mainActivityHook
import app.reseam.patches.youtubecommon.lithoFilter
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubecommon.registerLithoFilter
import app.reseam.youtube.misc.bindings.PostImageViewer
import app.reseam.youtube.misc.bindings.PostImageViewerFilter
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings

val openPostImagesFullscreen = patch(YouTubePatchStrings.openPostImagesFullscreen) {
    description(YouTubePatchStrings.openPostImagesFullscreenDescription)
    compatibleWith(YOUTUBE)
    dependsOn(lithoFilter, mainActivityHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Appearance, YouTubeStrings.sectionGeneral, AppearanceSettings.openPostImagesFullscreen))

    execute {
        registerLithoFilter(PostImageViewerFilter)
        saveImageCommand.before { whenTrue(call(PostImageViewer.openImages, protobufBytes(param(0)))) { returnVoid() } }
    }
}
