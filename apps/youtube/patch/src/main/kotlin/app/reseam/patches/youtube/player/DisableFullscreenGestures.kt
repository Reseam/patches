// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

internal val disableFullscreenGestures = patch {
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Player, YouTubeStrings.sectionFullscreen, PlayerSettings.disablePinchToZoom))

    execute {
        gate(PlayerSettings.disablePinchToZoom) {
            videoZoomGestures.forEach { alwaysReturn() }
        }
    }
}

internal const val SCALE_GESTURE = "android.view.ScaleGestureDetector"

// The video zoom starts its pinch where the fingers are; no other pinch in the player reads that.
internal val videoZoomPinchStart = method("video zoom pinch start") {
    params(SCALE_GESTURE)
    returns(Type.Void)
    calls { owner(SCALE_GESTURE); name("getFocusX") }
}

private val videoZoomGestures = methods("video zoom gestures") {
    inClass(klass(videoZoomPinchStart.owner))
    params(SCALE_GESTURE)
    returns(Type.Void)
}
