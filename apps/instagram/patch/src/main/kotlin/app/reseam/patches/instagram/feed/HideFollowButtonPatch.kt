// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.feed

import app.reseam.instagram.settings.AppearanceSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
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

private const val HEADER_STATE =
    "null cannot be cast to non-null type instagram.features.feed.ui.rows.mediaheader.domain.uicontract.MediaHeaderUiState"

val hideFollowButton = patch(InstagramPatchStrings.hideFollowButton) {
    description(InstagramPatchStrings.hideFollowButtonDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Appearance, InstagramStrings.sectionAppearance, AppearanceSettings.hideFollowButton))

    execute {
        gate(AppearanceSettings.hideFollowButton) {
            otherButtonShown.after { capture("otherButtonShown").assign(bool(true)) }
        }
    }
}

private val followButtonMeasure = method("followButtonMeasure") { strings("InlineFollowButtonComponent.measure() failed: thread=") }

private val followButton = method("followButton") { calls(klass(followButtonMeasure.owner).method("<init>")) }

// The header builds the Follow button, then drops it when another button takes its place.
private val otherButtonShown = method("postHeader") { strings(HEADER_STATE) }
    .point {
        invokeDirect { owner(followButton.owner); name("<init>") }
        then(within = 4) { opcode(Opcode.IGET_BOOLEAN) }
    }
    .captureAs("otherButtonShown", Type.Boolean)
