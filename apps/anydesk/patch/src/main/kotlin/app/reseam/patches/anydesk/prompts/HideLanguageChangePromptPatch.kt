// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.prompts

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings
import app.reseam.patches.anydesk.core.mainActivity

val hideLanguageChangePrompt = patch(AnyDeskPatchStrings.hideLanguageChangePrompt) {
    description(AnyDeskPatchStrings.hideLanguageChangePromptDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionPrompts, AnyDeskSettings.hideLanguageChangePrompt))

    execute {
        gate(AnyDeskSettings.hideLanguageChangePrompt) {
            languageChangePrompt.alwaysReturn()
        }
    }
}

private val languageChangePrompt = method("languageChangePrompt") {
    inClass(mainActivity)
    strings("ad.dlg.language_change.title")
}
