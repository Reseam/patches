// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.direct

import app.reseam.instagram.settings.AppearanceSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val hideInstants = patch(InstagramPatchStrings.hideInstants) {
    description(InstagramPatchStrings.hideInstantsDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Appearance, InstagramStrings.sectionAppearance, AppearanceSettings.hideInstants))

    execute {
        gate(AppearanceSettings.hideInstants) {
            // Instagram's own off path: the stack's view is hidden and its controller never created.
            cornerStackHidden.after { capture("hidden").assign(bool(true)) }
        }
    }
}

private val cornerStackHidden = method("instantsCornerStackBinder") {
    strings("prefetch_status_at_inbox_open")
    returns(Type.Void)
}.point { invokeStatic { params(USER_SESSION); returns(Type.Boolean) } }
    .next { resultOf(Type.Boolean) }
    .captureAs("hidden", Type.Boolean)
