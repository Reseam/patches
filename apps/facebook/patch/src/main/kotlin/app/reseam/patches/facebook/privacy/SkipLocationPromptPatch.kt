// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.privacy

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PrivacySettings
import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val skipLocationPrompt = patch(FacebookPatchStrings.skipLocationPrompt) {
    description(FacebookPatchStrings.skipLocationPromptDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Privacy, FacebookStrings.sectionPrivacy, PrivacySettings.skipLocationPrompt))

    execute {
        gate(PrivacySettings.skipLocationPrompt) {
            locationPromptFilter.alwaysReturn(false)
        }
    }
}

// The promotion filter that decides whether to ask for Location Services.
private val locationPromptFilter = method("locationPromptFilter") {
    strings("android.permission.ACCESS_COARSE_LOCATION")
    hasParam("com.facebook.interstitial.triggers.InterstitialTrigger")
    returns(Type.Boolean)
}

