// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.reels

import app.reseam.instagram.navigation.bindings.EdgeToEdge
import app.reseam.instagram.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.onShown
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.internal.reelsTabCreated

val fullScreenReels = patch(InstagramPatchStrings.fullScreenReels) {
    description(InstagramPatchStrings.fullScreenReelsDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Playback, PlaybackSettings.fullScreenReels))

    execute {
        onShown(PlaybackSettings.fullScreenReels) { returnValue(EdgeToEdge.drawsEdgeToEdge()) }
        gate(PlaybackSettings.fullScreenReels) {
            reelsBehindStatusBar.before {
                whenTrue(EdgeToEdge.drawsEdgeToEdge()) { returnTrue() }
            }
        }
    }
}

private val reelsBehindStatusBar = method("reelsTabBehindStatusBar") {
    inClass(klass(reelsTabCreated.owner))
    params()
    returns(Type.Boolean)
    opcode(Opcode.INSTANCE_OF)
    calls { params(USER_SESSION); returns(Type.Boolean) }
}.point { invokeStatic { params(USER_SESSION); returns(Type.Boolean) } }
    .callee("reelsBehindStatusBar")
