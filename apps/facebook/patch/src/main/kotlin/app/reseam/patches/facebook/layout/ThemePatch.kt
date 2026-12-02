// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.layout

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.ThemeSettings
import app.reseam.facebook.ui.bindings.ThemeColors
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val theme = patch(FacebookPatchStrings.theme) {
    description(FacebookPatchStrings.themeDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Appearance,
            FacebookStrings.sectionTheme,
            ThemeSettings.forceDarkMode,
            ThemeSettings.amoled,
            ThemeSettings.accentColor,
            ThemeSettings.customAccentColor,
            ThemeSettings.badgeColor,
            ThemeSettings.customBadgeColor,
            ThemeSettings.logoColor,
            ThemeSettings.customLogoColor,
        ),
    )

    execute {
        gate(ThemeSettings.forceDarkMode) {
            darkModeEnabled.alwaysReturn(true)
        }
        tokenColor.after { returnValue(ThemeColors.color(param(1), result, param(0))) }
        paletteColors.forEach { after { returnValue(ThemeColors.color(param(1), result, param(0))) } }
        tokenResource.after { returnValue(ThemeColors.resource(param(1), result)) }
        resourceColor.after { returnValue(ThemeColors.resourceColor(param(0), result, thisObject.fieldOfType(Type.Context))) }
    }
}

// Every screen's theme asks it; Meta's end-to-end tests force dark mode in it too.
private val darkModeEnabled = method("darkModeEnabled") {
    params()
    returns(Type.Boolean)
    calls { name("isRunningEndToEndTest") }
    accesses { type("com.facebook.prefs.theme.ThemePreferences\$State") }
}

// Resolves every design-system color token (Litho and views) of Facebook's default palette.
private val tokenColor = method("designTokenColor") {
    accesses { name("lightModeFallBackColorInt") }
    paramCount(2)
    returns(Type.Int)
    custom { !isStatic && parameterTypes[0] == Type.Context }
}

// Litho checks a component's own palette for the token first and falls back to the default palette.
private val paletteColors = methods("paletteColors") {
    paramCount(3)
    param(0, Type.Context)
    param(1, tokenColor.parameterTypes[1])
    returns(Type.Int)
    calls { returns("Ljava/lang/Integer;"); paramCount(3) }
}

// The color resource a token's theme attribute points at, for builders that take a resource id.
private val tokenResource = method("tokenResource") {
    accesses { name("lightModeFallBackColorRes") }
    calls { name("getResourceId") }
}

// Litho resolves every color resource id here.
private val resourceColor = method("resourceColor") {
    params(Type.Int)
    returns(Type.Int)
    calls { owner(Type.Context); name("getColor") }
}
