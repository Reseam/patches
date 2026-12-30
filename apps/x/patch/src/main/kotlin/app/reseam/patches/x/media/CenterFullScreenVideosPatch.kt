// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.VideoSettings
import app.reseam.x.settings.XStrings

val centerFullScreenVideos = patch(XPatchStrings.centerFullScreenVideos) {
    description(XPatchStrings.centerFullScreenVideosDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionVideo, VideoSettings.centerFullScreenVideos))

    execute {
        gate(VideoSettings.centerFullScreenVideos) {
            spaceUnderVideo.alwaysReturn(0)
            videoScale.before { param(CONTROL_BAR_HEIGHT).assign(int(0)) }
            controlBar.point { literal(OPAQUE_BLACK) }
                .captureAs("background", Type.Long)
                .after { capture("background").assign(long(0)) }
        }
    }
}

private const val CONTROL_BAR_HEIGHT = 2
private const val OPAQUE_BLACK = 0xFFL shl 56

private val videoPage = method("immersiveVideoPage") { calls(videoScale) }

private val spaceUnderVideo = method("spaceUnderVideo") {
    calledBy(videoPage)
    hasParam(Type.Boolean)
    hasParam("Ljava/lang/Float;")
    returns(Type.Int)
}

private val timeDisplayMode = klass("timeDisplayMode") { enumConstants("ELAPSED_AND_TOTAL", "REMAINING") }

private val controlBar = method("videoControlBar") {
    hasParam(timeDisplayMode.descriptor)
    literals(OPAQUE_BLACK)
}
