// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.Type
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

// X zooms a portrait video to fill the full-screen player when its shape is within 30% of the screen's.
private val ZOOM_TOLERANCE = 1.3f.toRawBits().toLong()

val fitFullScreenVideos = patch(XPatchStrings.fitFullScreenVideos) {
    description(XPatchStrings.fitFullScreenVideosDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionVideo, VideoSettings.fitFullScreenVideos))

    execute {
        // Zooming then only takes a video whose shape matches the screen, so nothing is cropped.
        gate(VideoSettings.fitFullScreenVideos) {
            videoScale.point { literal(ZOOM_TOLERANCE) }
                .captureAs("tolerance", Type.Float)
                .after { capture("tolerance").assign(float(1f)) }
        }
    }
}

private val scale = klass("videoScale") { enumConstants("Fit", "Zoom", "Fill") }

/** Picks how the full-screen player scales a video: Fit, or Zoom with the insets it leaves. */
internal val videoScale = method("immersiveVideoScale") {
    param(0, Type.Int)
    literals(ZOOM_TOLERANCE)
    accesses { owner(scale.descriptor); name("Zoom") }
    hasParam("Ljava/lang/Float;")
}
