// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patch.settings.valueOf
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.tapAndHoldSpeedLiteral
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.settings.YouTubeStrings

val enableSlideToSeek = patch {
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Controls, YouTubeStrings.sectionSeekbar, PlayerControlsSettings.slideToSeek, PlayerControlsSettings.slideToSeekAtSpeed))

    execute {
        val abCheck = slideToSeekMethod
            .point("slideToSeekCheck") { invokeVirtual { returns(Type.Boolean); paramCount(0) } }
            .callee()
        gate(PlayerControlsSettings.slideToSeek) {
            methods("slideToSeekCallers") {
                calls(abCheck)
            }.points { calls(abCheck) }.forEach {
                this
                    .next { resultOf(Type.Boolean) }
                    .captureAs("disabled", Type.Boolean)
                    .after { capture("disabled").assign(bool(false)) }
            }

            // YouTube only slides while paused; holding a playing video speeds it up instead.
            tapAndHoldSpeedLiteral
                .previous { invokeVirtual { owner("android.os.Handler"); name("removeCallbacks") } }
                .next { invokeVirtual { params(); returns(Type.Boolean) } }
                .next { resultOf(Type.Boolean) }
                .captureAs("playing", Type.Boolean)
                .after { whenFalse(valueOf(PlayerControlsSettings.slideToSeekAtSpeed)) { capture("playing").assign(bool(false)) } }

            fastForwardGesture
                .point { invokeVirtual { returns(Type.Boolean); params() } }
                .next { resultOf(Type.Boolean) }
                .captureAs("fastForward", Type.Boolean)
                .after { capture("fastForward").assign(bool(false)) }
        }
    }
}

private val slideToSeekMethod = method("slideToSeekMethod") {
    flags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns(Type.Void)
    params(Type.View, Type.Float)
    literals(67108864L)
}

private val fastForwardGesture = method("fastForwardGesture") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns(Type.Boolean)
    params()
    calls { owner(swipeClass.descriptor); returns(Type.Boolean) }
    inClass(klass("com.google.android.apps.youtube.app.watch.nextgenwatch.ui.NextGenWatchLayout"))
}
