// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.reels.pinned

import app.reseam.instagram.pinned.bindings.PeoplePicker
import app.reseam.instagram.pinned.bindings.PinnedInstagram
import app.reseam.instagram.pinned.bindings.PinnedRail
import app.reseam.instagram.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.descriptor
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.proto
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patch.settings.stored
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.DRAWABLE
import app.reseam.patches.instagram.core.IMAGE_URL
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.SIMPLE_IMAGE_URL
import app.reseam.patches.instagram.core.drawableId
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.lithoButtonStyle
import app.reseam.patches.instagram.core.lithoComponent
import app.reseam.patches.instagram.core.lithoImageButton
import app.reseam.patches.instagram.core.lithoScope
import app.reseam.patches.instagram.core.reelsShareIcon
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.refs.mediaRefs
import app.reseam.patches.instagram.refs.sessionRefs
import app.reseam.patches.instagram.refs.userRefs

val pinnedPeople = patch(InstagramPatchStrings.pinnedPeople) {
    description(InstagramPatchStrings.pinnedPeopleDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck, mediaRefs, userRefs, sessionRefs)
    settings(
        instagramSettings,
        section(InstagramSettingsPages.Playback, PlaybackSettings.pinPeople),
        stored(PlaybackSettings.pinnedPeople),
    )

    execute {
        val emptyPicture = drawableId("profile_anonymous_user")
        PinnedInstagram.emptyPicture.implement { returnValue(int(emptyPicture)) }
        PinnedInstagram.photo.implement {
            val url = newInstance(SIMPLE_IMAGE_URL, proto(Type.Void, Type.String), param(0))
            val size = param(1)
            val ringWidth = param(2)
            val white = int(-1)
            val transparent = int(0)
            returnValue(newInstance(avatar.owner, avatar.proto, url, string(SOURCE_NAME), size, ringWidth, white, transparent))
        }
        PinnedInstagram.addButton.implement {
            val style = lithoButtonStyle(size = param(2), label = param(4), key = param(5), click = param(6), margin = param(3))
            param(0).cast(railChildAdded.owner).call(railChildAdded, lithoImageButton(param(1), style))
            returnVoid()
        }
        implementReelShare()
        implementSending()
        implementShareSheetPeople()
        implementPeopleSearch()

        appEntry { PinnedRail.init(application) }

        shareButtonsAdded.all.also { check(it.isNotEmpty()) { "The rail adds no share button" } }.forEach {
            it.captureArgumentAs("rail", 0).captureArgumentAs("share", 1).before {
                PinnedRail.shareAdded(capture("rail"), capture("share"))
            }
        }

        onAction(PlaybackSettings.pinPeople) { PeoplePicker.choose(activity) }
    }
}

private val rail = method("reelsRail") {
    strings("clips_ufi_more_button_component")
    returns(lithoComponent)
    hasParam(lithoScope)
}

private val shareButtonsAdded = rail.points("shareButtonsAdded") {
    invokeVirtual { params(lithoComponent); returns(Type.Void) }
    argument(1) { resultOf(reelsShareIcon.owner) }
}

private val railChildAdded = rail.point("railChildAdded") { invokeVirtual { params(lithoComponent); returns(Type.Void) } }.callee()

private val avatarValues = arrayOf(IMAGE_URL, Type.String, Type.Int, Type.Int, Type.Int, Type.Int)

private val avatar = klass("avatar") {
    extends(DRAWABLE)
    hasInstanceField(IMAGE_URL)
    custom { methods.any { it.name == "<init>" && it.parameterTypes == avatarValues.map(::descriptor) } }
}.method("<init>") { params(*avatarValues) }
