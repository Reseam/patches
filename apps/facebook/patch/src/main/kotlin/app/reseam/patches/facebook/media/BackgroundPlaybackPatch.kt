// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.media

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.dex.Opcode
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.PLAYER_ORIGIN
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

private val manager = klass("com.facebook.video.bgplayback.manager.BackgroundPlaybackManager")

// Facebook's own handler resumes a video in a background player with its playback notification, but only fullscreen
// players register it and its checks turn every other player away.
val backgroundPlayback = patch(FacebookPatchStrings.backgroundPlayback) {
    description(FacebookPatchStrings.backgroundPlaybackDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Video, FacebookStrings.sectionPlayback, PlaybackSettings.backgroundPlayback))

    execute {
        gate(PlaybackSettings.backgroundPlayback) {
            manager.method("<init>").after {
                thisObject.field(handlers).callInterface(Type.List, "add", proto(Type.Boolean, Type.Object), newInstance(handlerCheck.owner))
            }
            handlerSetting.after { capture("enabled").assign(bool(true)) }
            eligibleVideo.alwaysReturn(true)
            playerTypeCheck.after { capture("type").assign(capture("fullscreen")) }
        }
    }
}

private val handlers = manager.fieldOfType(Type.List)

// Fullscreen's handler: the one that checks the video with its player origin.
private val handlerCheck = method("backgroundHandlerCheck") {
    calls(method("backgroundVolume") { strings("video_background_orion_init_volume") })
    calls { hasParam(PLAYER_ORIGIN); returns(Type.Boolean) }
    returns(Type.Boolean)
}

private val handlerSetting = handlerCheck.point { invokeStatic { returns(Type.Boolean); paramCount(1) } }
    .next { opcode(Opcode.MOVE_RESULT) }
    .captureAs("enabled")

private val eligibleVideo = handlerCheck
    .point { invokeStatic { hasParam(PLAYER_ORIGIN); returns(Type.Boolean) } }
    .callee("backgroundEligibleVideo")

// The record's player type against FULL_SCREEN_PLAYER, the only compare that branches on inequality.
private val playerTypeCheck = handlerCheck
    .point { opcode(Opcode.IGET_OBJECT); then { opcode(Opcode.SGET_OBJECT) }; then { opcode(Opcode.IF_NE) } }
    .previous { opcode(Opcode.IGET_OBJECT) }
    .captureAs("type")
    .next { opcode(Opcode.SGET_OBJECT) }
    .captureAs("fullscreen")
