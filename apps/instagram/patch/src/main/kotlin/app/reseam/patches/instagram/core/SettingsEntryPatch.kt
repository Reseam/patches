// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.core

import app.reseam.instagram.settings.bindings.InstagramSettingsEntry
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patches.instagram.InstagramPatchStrings

val settingsEntry = patch(InstagramPatchStrings.settingsEntry) {
    description(InstagramPatchStrings.settingsEntryDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(instagramSettings)

    execute {
        appEntry { InstagramSettingsEntry.init(application) }
    }
}
