// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.prompts

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings
import app.reseam.patches.anydesk.core.overrideConfig

val hideSetupPrompts = patch(AnyDeskPatchStrings.hideSetupPrompts) {
    description(AnyDeskPatchStrings.hideSetupPromptsDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionPrompts, AnyDeskSettings.hideSetupPrompts))

    execute {
        gate(AnyDeskSettings.hideSetupPrompts) {
            overrideConfig("ad.ui.enable.dialog.privacy_policy", false)
            overrideConfig("ad.ui.enable.dialog.setup_prompt", false)
            overrideConfig("ad.ui.enable.dialog.overlay_permission", false)
        }
    }
}
