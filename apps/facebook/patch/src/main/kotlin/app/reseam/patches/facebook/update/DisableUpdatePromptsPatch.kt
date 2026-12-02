// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.update

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.UpdateSettings
import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

// What evaluateQPFilter answers for a filter that did not pass.
private const val FILTER_FAILED = 2

val disableUpdatePrompts = patch(FacebookPatchStrings.disableUpdatePrompts) {
    description(FacebookPatchStrings.disableUpdatePromptsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Advanced, FacebookStrings.sectionUpdates, UpdateSettings.disableUpdatePrompts))

    execute {
        gate(UpdateSettings.disableUpdatePrompts) {
            updateOverCellularFilter.alwaysReturn(false)
            updateOwnershipFilter.alwaysReturn(false)
            appManagerForceSync.alwaysReturn()
            chatPromotionFilter.before {
                whenTrue(string("app_max_version").callVirtual(Type.String, "equals", proto(Type.Boolean, Type.Object), param(0))) {
                    returnValue(int(FILTER_FAILED))
                }
            }
        }
    }
}

private val updateOverCellularFilter = method("updateOverCellularFilter") {
    strings("is_preference_allowed_by_user")
    returns(Type.Boolean)
}

private val updateOwnershipFilter = method("updateOwnershipFilter") {
    strings("check_and_generate_update_ownership_intent_if_needed")
    returns(Type.Boolean)
}

private val appManagerForceSync = method("appManagerForceSync") {
    strings("param key missing")
    returns(Type.Void)
}

private val chatPromotionFilter =
    klass("com.facebook.messaging.quickpromotion.filter.QPFilterDispatcher").method("evaluateQPFilter")
