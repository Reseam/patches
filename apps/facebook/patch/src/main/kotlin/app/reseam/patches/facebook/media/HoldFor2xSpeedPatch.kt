// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.media

import app.reseam.facebook.media.bindings.HoldSpeed
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val holdFor2xSpeed = patch(FacebookPatchStrings.holdFor2xSpeed) {
    description(FacebookPatchStrings.holdFor2xSpeedDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Video, FacebookStrings.sectionPlayback, PlaybackSettings.holdFor2x))

    execute {
        HoldSpeed.setSpeed.implement {
            param(0).cast(videoBound.owner).call(speedSetter, param(1))
            returnVoid()
        }
        playerPlay.before { HoldSpeed.playing(thisObject) }
        reelLongPress.before { whenTrue(HoldSpeed.start(lastParam.cast(Type.View))) { returnTrue() } }
    }
}

// Opens a reel's long-press menu, from the reel controls and from its gesture view.
private val reelLongPress = method("reelLongPress") { strings("long_press_menu_open") }
