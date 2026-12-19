// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.customization

import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.PrivacySettings
import app.reseam.instagram.settings.bindings.InstagramSettingsEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings

val hideReseamSettings = patch(InstagramPatchStrings.hideReseamSettings) {
    description(InstagramPatchStrings.hideReseamSettingsDescription)
    compatibleWith(INSTAGRAM)
    settings(instagramSettings, section(InstagramSettingsPages.GhostMode, InstagramStrings.sectionPrivacy, PrivacySettings.hideReseamSettings))

    execute {
        onAction(PrivacySettings.hideReseamSettings) { InstagramSettingsEntry.hideUntilRestart(activity) }
    }
}
