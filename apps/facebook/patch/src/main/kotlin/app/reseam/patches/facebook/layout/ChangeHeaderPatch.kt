// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.layout

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.ThemeSettings
import app.reseam.facebook.ui.bindings.Header
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.facebook.core.wordmarkLogo

val changeHeader = patch(FacebookPatchStrings.changeHeader) {
    description(FacebookPatchStrings.changeHeaderDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Appearance, FacebookStrings.sectionTheme, ThemeSettings.headerText))

    execute {
        wordmarkLogo.after { Header.replaceLogo(capture("logo").cast("android.widget.ImageView")) }
    }
}
