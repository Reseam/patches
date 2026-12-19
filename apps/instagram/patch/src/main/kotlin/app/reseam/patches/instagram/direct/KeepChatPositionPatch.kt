// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.direct

import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.InteractionSettings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val keepChatPosition = patch(InstagramPatchStrings.keepChatPosition) {
    description(InstagramPatchStrings.keepChatPositionDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Social, InstagramStrings.sectionSocial, InteractionSettings.keepChatPosition))

    execute {
        gate(InteractionSettings.keepChatPosition) {
            // At the bottom the new message still has to come into view.
            scrollAfterSending.before {
                whenFalse(thisObject.call(isAtBottom)) { returnVoid() }
            }
        }
    }
}

private val scrollAfterSending = method("messageSent") {
    strings("DirectFragment.DIRECT_FRAGMENT_ARGUMENT_CTD_AD_DEFERRED_THREAD_LANDING")
    paramCount(4)
    param(3, Type.Int)
    returns(Type.Void)
}.point { invokeVirtual { params(Type.Int); returns(Type.Void) } }
    .callee("scrollAfterSending")

private val isAtBottom = method("isAtBottom") {
    inClass(klass(scrollAfterSending.owner))
    params()
    returns(Type.Boolean)
}
