// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.fonts

import app.reseam.fonts.bindings.Fonts
import app.reseam.fonts.settings.FontSettings
import app.reseam.patch.CompatiblePackage
import app.reseam.patch.ReseamPatch
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.SettingsHost
import app.reseam.patch.settings.SettingsSection
import app.reseam.patch.settings.onAction

val fontSettings = arrayOf(FontSettings.font, FontSettings.fontFile)

/** Draws [app]'s text in the font chosen in its settings; [section] places [fontSettings] on [host]'s screen. */
fun customFontFor(app: CompatiblePackage, host: SettingsHost, section: SettingsSection): ReseamPatch =
    patch(FontPatchStrings.customFont) {
        description(FontPatchStrings.customFontDescription)
        compatibleWith(app)
        dependsOn(fontRedirects)
        settings(host, section)

        execute {
            appEntry { Fonts.init(application) }
            onAction(FontSettings.fontFile) { Fonts.pickFont(activity) }
        }
    }
