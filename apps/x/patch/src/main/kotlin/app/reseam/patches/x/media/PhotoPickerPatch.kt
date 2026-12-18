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
import app.reseam.patches.x.featureswitches.forceFeatureSwitch
import app.reseam.x.settings.MediaSettings
import app.reseam.x.settings.XStrings

val photoPicker = patch(XPatchStrings.photoPicker) {
    description(XPatchStrings.photoPickerDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionMedia, MediaSettings.photoPicker))

    execute {
        forceFeatureSwitch("x_lite_composer_gallery_picker_enabled", MediaSettings.photoPicker)
        forceFeatureSwitch("xchat_composer_gallery_picker_enabled", MediaSettings.photoPicker)
    }
}
