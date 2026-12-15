// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.misc

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings
import app.reseam.patches.anydesk.core.configKey
import app.reseam.patches.anydesk.core.configValue
import app.reseam.patches.anydesk.core.mainActivity

private const val SHOW_TOGGLE_KEY = "KEY_UI_SHOW_AD1_CHECK"

val showAnyDeskOneToggle = patch(AnyDeskPatchStrings.showAnyDeskOneToggle) {
    description(AnyDeskPatchStrings.showAnyDeskOneToggleDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionLayout, AnyDeskSettings.showAnyDeskOneToggle))

    execute {
        gate(AnyDeskSettings.showAnyDeskOneToggle) {
            anyDeskOneToggleShown.after { capture("anyDeskOneToggleShown").assign(int(1)) }
        }
    }
}

private val anyDeskOneToggleShown = method("anyDeskOneToggle") {
    inClass(mainActivity)
    strings("ad.titlebar.enable_anydesk_one")
}
    .configValue(configKey(SHOW_TOGGLE_KEY), Type.Int)
    .captureAs("anyDeskOneToggleShown", Type.Int)
