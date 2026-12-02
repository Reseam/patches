// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.privacy

import app.reseam.facebook.privacy.bindings.SearchHistory
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PrivacySettings
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.forwardedParams
import app.reseam.patches.facebook.core.signatureCheck

private const val SETTABLE_FUTURE = "com.google.common.util.concurrent.SettableFuture"

val disableSearchHistory = patch(FacebookPatchStrings.disableSearchHistory) {
    description(FacebookPatchStrings.disableSearchHistoryDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Privacy, FacebookStrings.sectionPrivacy, PrivacySettings.disableSearchHistory))

    execute {
        SearchHistory.send.implement {
            returnValue(call(mutationSender, *forwardedParams(mutationSender)))
        }
        recentSearchMutation.redirectTo(SearchHistory.saveRecentSearch)
    }
}

private val recentSearchMutation = method("recentSearchSaver") { strings("sts_metadata_json") }
    .point { invokeStatic { returns(SETTABLE_FUTURE) } }

private val mutationSender = recentSearchMutation.callee("mutationSender")
