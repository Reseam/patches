// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.direct

import app.reseam.instagram.settings.AppearanceSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.internal.ACCOUNTS_TO_FOLLOW
import app.reseam.patches.instagram.internal.inboxSectionShown

val hideInboxSuggestions = patch(InstagramPatchStrings.hideInboxSuggestions) {
    description(InstagramPatchStrings.hideInboxSuggestionsDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Appearance, InstagramStrings.sectionAppearance, AppearanceSettings.hideInboxSuggestions))

    execute {
        gate(AppearanceSettings.hideInboxSuggestions) {
            inboxSectionShown.before {
                whenTrue(string(ACCOUNTS_TO_FOLLOW).callVirtual(Type.String, "equals", proto(Type.Boolean, Type.Object), param(1))) { returnFalse() }
            }
        }
    }
}
