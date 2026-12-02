// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.privacy

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PrivacySettings
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.screenshots.clearSecureFlags
import app.reseam.screenshots.bindings.SecureFlags

val allowScreenshots = patch(FacebookPatchStrings.allowScreenshots) {
    description(FacebookPatchStrings.allowScreenshotsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Privacy, FacebookStrings.sectionPrivacy, PrivacySettings.allowScreenshots))

    execute {
        appEntry {
            SecureFlags.gateOn(string(PrivacySettings.allowScreenshots.key), bool(PrivacySettings.allowScreenshots.default))
        }
        log.info("Cleared the secure flag at ${clearSecureFlags()} call sites")
    }
}
