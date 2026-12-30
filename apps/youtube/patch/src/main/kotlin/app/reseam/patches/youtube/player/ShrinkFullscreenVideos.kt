// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.playerTypeHook
import app.reseam.youtube.playerui.bindings.Fullscreen
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

private val pinchedScale = method("pinched video scale") {
    inClass(klass(videoZoomPinchStart.owner))
    params(SCALE_GESTURE)
    returns(Type.Float)
}

private val smallestScale = pinchedScale.point("smallest video scale") { literal(0.98f.toRawBits().toLong()) }

// Near its full size a video snaps back to it, and this decides that while the fingers move.
private val snapsToFullSize = method("video zoom pinch") {
    inClass(klass(videoZoomPinchStart.owner))
    params(SCALE_GESTURE)
    returns(Type.Void)
    calls(pinchedScale)
}.point("pinched video scale") { calls(pinchedScale) }.next { opcode(Opcode.CMPG_FLOAT) }

// The first comparison belongs to videos that only snap between two sizes.
private val keepsSize = method("video zoom pinch end") {
    inClass(klass(videoZoomPinchStart.owner))
    params(Type.Boolean)
    returns(Type.Void)
    literals(1f.toRawBits().toLong())
    opcode(Opcode.CMPL_FLOAT)
}.point("snapping video scale") { opcode(Opcode.CMPL_FLOAT) }.next { opcode(Opcode.CMPL_FLOAT) }

private val keptSize = keepsSize.next { invoke { params(Type.Boolean) } }
private val keepSize = keptSize.callee()

// Its parameter tells whether the user asked for it. YouTube also calls it for each new video.
private val returnToFullSize = keptSize.next { invoke { params(Type.Boolean) } }.callee()

internal val shrinkFullscreenVideos = patch {
    compatibleWith(YOUTUBE)
    dependsOn(playerTypeHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Player, YouTubeStrings.sectionFullscreen, PlayerSettings.shrinkFullscreenVideos))

    execute {
        val scale = keepsSize.writer(0).field()
        gate(PlayerSettings.shrinkFullscreenVideos) {
            smallestScale.captureAs("smallest", Type.Float).after {
                capture("smallest").assign(Fullscreen.smallestScale(capture("smallest")))
            }
            pinchedScale.after { Fullscreen.onPinch(result) }
            snapsToFullSize.captureAs("comparison", Type.Int).captureArgumentAs("scale", 0, Type.Float).after {
                capture("comparison").assign(Fullscreen.compareToFullSize(capture("comparison"), capture("scale")))
            }
            keepsSize.captureAs("comparison", Type.Int).after {
                capture("comparison").assign(Fullscreen.compareToFullSize(capture("comparison"), thisObject.field(scale)))
            }
            returnToFullSize.before {
                whenTrue(param(0)) { Fullscreen.onReset() }
                whenTrue(Fullscreen.keepsShrunkSize()) {
                    thisObject.call(keepSize, bool(false))
                    returnVoid()
                }
            }
        }
    }
}
