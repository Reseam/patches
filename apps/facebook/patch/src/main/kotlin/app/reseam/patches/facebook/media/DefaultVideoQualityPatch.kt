// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.media

import app.reseam.facebook.media.bindings.VideoQuality
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val defaultVideoQuality = patch(FacebookPatchStrings.defaultVideoQuality) {
    description(FacebookPatchStrings.defaultVideoQualityDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Video, FacebookStrings.sectionPlayback, PlaybackSettings.defaultQuality))

    execute {
        VideoQuality.pick.implement {
            param(0).cast(qualityPick.owner).call(qualityPick, param(1))
            returnVoid()
        }
        VideoQuality.picked.implement { returnValue(param(0).cast(qualityPick.owner).field(pickedFormat)) }
        // A quality picked in the player's menu stays.
        formatsKnown.after { whenNull(thisObject.field(pickedFormat)) { VideoQuality.apply(thisObject) } }
    }
}

// The player's Quality menu: picks the format with this label, which adaptive streaming then keeps to.
// The adaptive bitrate evaluator; its one String setter picks the format with this label.
private val abrEvaluator get() = klass(method("abrSegments") { strings("format missing id -- skipping") }.owner)

private val qualityPick = method("qualityPick") {
    inClass(abrEvaluator)
    params(Type.String)
    returns(Type.Void)
}

private val pickedFormat = qualityPick.field("pickedFormat") { owner(qualityPick.owner); type(Type.String) }

private val formatsStore = method("formatsStore") {
    inClass(klass(qualityPick.owner))
    paramCount(2)
    returns(Type.Void)
}

// Hands the evaluator a stream's formats. The store itself has no room for code: a wide local shares a parameter register.
private val formatsKnown = method("formatsKnown") {
    inClass(klass(qualityPick.owner))
    paramCount(1)
    returns(Type.Void)
    calls(formatsStore)
}
