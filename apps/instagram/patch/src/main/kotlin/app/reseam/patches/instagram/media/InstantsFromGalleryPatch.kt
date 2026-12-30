// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media

import app.reseam.instagram.instants.bindings.InstantsGallery
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.MediaSettings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.BOOLEAN
import app.reseam.patches.instagram.core.FRAGMENT
import app.reseam.patches.instagram.core.FRAGMENT_ACTIVITY
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.LONG
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.internal.INSTANTS_CAMERA_MODEL
import app.reseam.patches.instagram.internal.currentInstantsPage
import app.reseam.patches.instagram.internal.instantsClosed
import app.reseam.patches.instagram.internal.instantsOpened
import app.reseam.patches.instagram.internal.instantsPageShown

private const val BITMAP = "android.graphics.Bitmap"
private const val STILL_ID = 3
private const val WAIT_FOR_STILL = 5

val instantsFromGallery = patch(InstagramPatchStrings.instantsFromGallery) {
    description(InstagramPatchStrings.instantsFromGalleryDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Media, InstagramStrings.sectionMedia, MediaSettings.instantsFromGallery))

    execute {
        gate(MediaSettings.instantsFromGallery) {
            instantsOpened.after {
                val activity = thisObject.callVirtual(FRAGMENT, "requireActivity", proto(FRAGMENT_ACTIVITY))
                InstantsGallery.attach(thisObject, param(0), currentInstantsPage(thisObject), activity)
            }
            instantsPageShown.after { InstantsGallery.showPage(param(1)) }
            instantsClosed.before { InstantsGallery.detach(thisObject) }
            instantCaptured.before {
                val picked = InstantsGallery.take(param(0).cast(BITMAP))
                whenNotNull(picked) {
                    // Instagram also takes a sharper still and may upload that one, so the still goes with the frame it belongs to.
                    call(discardStill, thisObject.fieldOfType(INSTANTS_CAMERA_MODEL), param(STILL_ID).cast(LONG))
                    param(0).assign(picked)
                    param(STILL_ID).assign(nullObject)
                    param(WAIT_FOR_STILL).assign(callStatic(BOOLEAN, "valueOf", proto(BOOLEAN, Type.Boolean), bool(false)))
                }
            }
        }
    }
}

private val instantCaptured = method("instantCaptured") {
    strings("capture_end", "compose_start")
    paramCount(8)
    returns(Type.Object)
}

private val discardStill = method("discardStill") {
    inClass(klass(INSTANTS_CAMERA_MODEL))
    params(INSTANTS_CAMERA_MODEL, LONG)
    returns(Type.Void)
}
