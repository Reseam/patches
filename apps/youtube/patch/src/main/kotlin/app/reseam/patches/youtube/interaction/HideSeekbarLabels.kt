// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.invoke
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE_PACKAGE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.playerui.bindings.SeekbarLabels
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.settings.YouTubeStrings

private const val FRAME_LAYOUT = "android.widget.FrameLayout"

val hideSeekbarLabels = patch(YouTubePatchStrings.hideSeekbarLabels) {
    description(YouTubePatchStrings.hideSeekbarLabelsDescription)
    compatibleWith(YOUTUBE_PACKAGE("21.23.492", "21.40.166", "21.51.370"))
    settings(youTubeSettings, section(YouTubeSettingsPages.Controls, YouTubeStrings.sectionSeekbar, PlayerControlsSettings.hideSeekbarLabels))

    execute {
        val holdSpeed = resources.id("string", "speedmaster_edu_text")?.toLong() ?: error("string/speedmaster_edu_text is missing")
        // Scrubbing shows its time in the same label through another method, and keeps it.
        gate(PlayerControlsSettings.hideSeekbarLabels) {
            doubleTapLabel.after { SeekbarLabels.hideLabel(thisObject.fieldOfType(FRAME_LAYOUT)) }
            method("hold speed label") {
                literals(holdSpeed)
                calls { params(FRAME_LAYOUT, Type.String, quickSeekKind) }
            }.point("hold speed label shown") { literal(holdSpeed) }
                .next { invoke { params(FRAME_LAYOUT, Type.String, quickSeekKind); returns(Type.Void) } }
                .captureArgumentAs("label", 1, FRAME_LAYOUT)
                .after { SeekbarLabels.hideLabel(capture("label")) }
        }
    }
}

private val doubleTapLabel = method("double tap label") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramCount(2)
    param(0, "java.lang.CharSequence")
    returns(Type.Void)
    strings("quickSeekAnimationListener", "viewContainer")
}

private val quickSeekKind: String
    get() = doubleTapLabel.parameterTypes[1]
