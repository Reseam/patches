// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.featureswitches.forceFeatureSwitches
import app.reseam.x.settings.MediaSettings
import app.reseam.x.settings.XStrings

val continueThreadMedia = patch(XPatchStrings.continueThreadMedia) {
    description(XPatchStrings.continueThreadMediaDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionMedia, MediaSettings.continueThreadMedia))

    execute {
        forceFeatureSwitches(MediaSettings.continueThreadMedia, "immersive_thread_media_continuation_enabled" to "true")
    }
}
