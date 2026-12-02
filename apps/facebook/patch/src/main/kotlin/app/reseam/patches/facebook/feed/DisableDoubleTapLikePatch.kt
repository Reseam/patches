// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val disableDoubleTapLike = patch(FacebookPatchStrings.disableDoubleTapLike) {
    description(FacebookPatchStrings.disableDoubleTapLikeDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Video, FacebookStrings.sectionPlayback, PlaybackSettings.disableDoubleTapLike))

    execute {
        gate(PlaybackSettings.disableDoubleTapLike) {
            reelDoubleTapLike.alwaysReturn()
            feedDoubleTapDisabled.after { capture("disabled").assign(bool(true)) }
        }
    }
}

// Likes a reel on a double tap; the Like button likes through another method.
private val reelDoubleTapLike = method("reelDoubleTapLike") {
    inClass(klass("reelLikes") { strings("short_form_video_viewer_activity") })
    paramCount(3)
    returns(Type.Void)
}

// The reaction burst a double tap draws over the post.
private val reactionBurst = method("reactionBurst") {
    strings("scaleX", "rotation", "environment")
    hasParam("android.view.MotionEvent")
}

// Facebook's own "double tap disabled" flag on the view holding feed photos and videos: no heart, no like.
private val feedDoubleTapDisabled = method("feedDoubleTap") {
    name("onDoubleTap")
    params("android.view.MotionEvent")
    accesses { owner(reactionBurst.owner) }
}.point { field { owner(reactionBurst.owner); type(Type.Boolean) } }.captureAs("disabled")
