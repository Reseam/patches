// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.layout

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings
import app.reseam.patches.anydesk.core.overrideConfig

val showAnyDeskOneToggle = patch(AnyDeskPatchStrings.showAnyDeskOneToggle) {
    description(AnyDeskPatchStrings.showAnyDeskOneToggleDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionLayout, AnyDeskSettings.showAnyDeskOneToggle))

    execute {
        gate(AnyDeskSettings.showAnyDeskOneToggle) {
            overrideConfig("ad.ui.show_ad1_check", true)
        }
    }
}
