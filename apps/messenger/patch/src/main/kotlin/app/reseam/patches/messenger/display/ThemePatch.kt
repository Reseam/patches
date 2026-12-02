// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.display

import app.reseam.messenger.display.bindings.Display
import app.reseam.messenger.display.bindings.ThemeColors
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.ThemeSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

private const val SCHEMES = "com.facebook.mig.scheme.schemes"

val theme = patch(MessengerPatchStrings.theme) {
    description(MessengerPatchStrings.themeDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(
        messengerSettings,
        section(
            MessengerSettingsPages.Appearance,
            MessengerStrings.sectionTheme,
            ThemeSettings.accentColor,
            ThemeSettings.customAccentColor,
            ThemeSettings.paletteStyle,
            ThemeSettings.lightModeAccent,
            ThemeSettings.darkBackground,
            ThemeSettings.customDarkBackground,
            ThemeSettings.lightModeGrays,
        ),
    )

    execute {
        appEntry { Display.init(application) }
        mapOf(true to "DarkColorScheme", false to "LightColorScheme").forEach { (dark, scheme) ->
            tokenColor(scheme).after { returnValue(ThemeColors.themed(result, bool(dark))) }
        }
    }
}

// Every Mig color token resolves through its scheme's one-token lookup; the token interface is obfuscated.
private fun tokenColor(scheme: String) = method("tokenColor $scheme") {
    inClass(klass("$SCHEMES.$scheme"))
    returns(Type.Int)
    paramCount(1)
    custom { !parameterTypes[0].startsWith("Ljava/") }
}
