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

val blockWatchHistory = patch(FacebookPatchStrings.blockWatchHistory) {
    description(FacebookPatchStrings.blockWatchHistoryDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Privacy, FacebookStrings.sectionPrivacy, PrivacySettings.blockWatchHistory, PrivacySettings.blockWatchTime))

    execute {
        gate(PrivacySettings.blockWatchHistory) {
            reelsSeenReport.alwaysReturn()
            watchPositionReport.alwaysReturn()
        }
        gate(PrivacySettings.blockWatchTime) {
            watchTimeReport.alwaysReturn()
        }
    }
}

private val reelsSeenReport = method("reelsSeenReport") { strings("FbShortsSeenStateMutation") }

private val watchPositionReport = method("watchPositionReport") {
    strings("SfdAdsDataController not initialized")
    hasParam(Type.String)
    hasParam(Type.Int)
}

private val watchTimeReport = method("watchTimeReport") { strings("VOD/Reels") }
