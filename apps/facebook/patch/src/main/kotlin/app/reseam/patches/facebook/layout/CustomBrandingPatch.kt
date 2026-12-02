// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.layout

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.ThemeSettings
import app.reseam.facebook.ui.bindings.Branding
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.mainActivityCreated
import app.reseam.patches.facebook.core.mainActivityOfDelegate
import app.reseam.patches.facebook.core.signatureCheck

val customBranding = patch(FacebookPatchStrings.customBranding) {
    description(FacebookPatchStrings.customBrandingDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Appearance, FacebookStrings.sectionTheme, ThemeSettings.appIcon))

    execute {
        mainActivityCreated.after { Branding.applyIcon(thisObject.field(mainActivityOfDelegate)) }
    }
}
