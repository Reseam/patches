// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.disablePagerSwipes
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.verticalPager
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.VideoSettings
import app.reseam.x.settings.XStrings

val disableVideoFeed = patch(XPatchStrings.disableVideoFeed) {
    description(XPatchStrings.disableVideoFeedDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionVideo, VideoSettings.disableVideoFeed))

    execute {
        val swipeHint = method("videoSwipeHint") { literals(stringId("immersive_video_swipe_nudge_hint")) }
        // The full-screen video viewer, the only screen that draws a vertical pager and the hint to swipe it.
        val videoFeed = method("videoFeed") {
            calls(verticalPager)
            calls(swipeHint)
        }
        videoFeed.disablePagerSwipes(verticalPager, VideoSettings.disableVideoFeed)
        gate(VideoSettings.disableVideoFeed) {
            swipeHint.alwaysReturn()
            // A finished video would otherwise scroll on by itself.
            playerSettings.point { string("persistent_video_settings_auto_advance_enabled") }
                .next { resultOf(Type.Boolean) }
                .captureAs("autoAdvance")
                .after { capture("autoAdvance").assign(bool(false)) }
        }
    }
}

/** Loads the player's settings. Its menu also has a copy of their names. */
private val playerSettings = method("playerSettings") {
    strings("persistent_video_settings_auto_advance_enabled")
    flags(AccessFlags.CONSTRUCTOR)
}
