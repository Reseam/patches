// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.media

import app.reseam.facebook.media.bindings.PictureInPicture
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

// Facebook keeps Reels picture-in-picture behind server flags, a memory limit and square-or-taller videos.
val pictureInPicture = patch(FacebookPatchStrings.pictureInPicture) {
    description(FacebookPatchStrings.pictureInPictureDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Video, FacebookStrings.sectionPlayback, PlaybackSettings.pictureInPicture))

    execute {
        gate(PlaybackSettings.pictureInPicture) {
            pipAllowed.before { whenTrue(PictureInPicture.supported(param(0))) { returnTrue() } }
            reelSurfaceAllowed.alwaysReturn(true)
            pipShape.before { returnValue(PictureInPicture.shapeFits(param(0))) }
        }
    }
}

private val pipAllowed = method("pipAllowed") {
    strings("android.software.picture_in_picture")
    params(Type.Activity)
    returns(Type.Boolean)
}

private val pipShape = method("pipShape") {
    inClass(klass(pipAllowed.owner))
    params(Type.Int)
    returns(Type.Boolean)
    custom { isStatic }
}

private val reelPipArming = method("reelPipArming") { strings("ai_styles_receiver"); hasParam(Type.Activity); returns(Type.Void) }

private val reelSurfaceAllowed = method("reelPipSurface") {
    inClass(klass(reelPipArming.owner))
    paramCount(1)
    returns(Type.Boolean)
    custom { isStatic }
}
