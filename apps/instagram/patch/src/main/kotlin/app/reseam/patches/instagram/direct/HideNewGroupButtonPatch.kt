// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.direct

import app.reseam.instagram.settings.AppearanceSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val hideNewGroupButton = patch(InstagramPatchStrings.hideNewGroupButton) {
    description(InstagramPatchStrings.hideNewGroupButtonDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Appearance, InstagramStrings.sectionAppearance, AppearanceSettings.hideNewGroupButton))

    execute {
        val buttonId = resources.id("id", "direct_send_to_group_button_vertical")?.toLong() ?: error("id/direct_send_to_group_button_vertical missing")
        val shareComposer = method("shareComposerCreated") { literals(buttonId) }
        gate(AppearanceSettings.hideNewGroupButton) {
            // Labels the button and shows it once several people are picked; until then it stays hidden.
            method("showGroupButton") {
                inClass(klass(shareComposer.owner))
                params(Type.List, Type.Boolean, USER_SESSION)
                returns(Type.Void)
            }.alwaysReturn()
        }
    }
}
