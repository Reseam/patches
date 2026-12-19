// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.theme

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.ref
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.COMPOSER
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XColors
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.fieldsByLabel
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.disableFeatureSwitches
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.settings.AppearanceSettings
import app.reseam.x.settings.XStrings
import app.reseam.x.theme.bindings.XTheme

val themes = patch(XPatchStrings.themes) {
    description(XPatchStrings.themesDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(
        xSettings,
        section(XSettingsPages.Appearance, XStrings.sectionTheme, AppearanceSettings.darkTheme, AppearanceSettings.accentColor, AppearanceSettings.customAccentColor, AppearanceSettings.twitterBranding),
    )

    val twitterAppIdentity = boolOption(
        "twitterAppIdentity",
        title = XPatchStrings.themesTwitterAppIdentity,
        description = XPatchStrings.themesTwitterAppIdentityDescription,
        default = false,
    )

    execute {
        appEntry { XTheme.init(application) }
        addTwitterBranding(options[twitterAppIdentity])
        disableFeatureSwitches(AppearanceSettings.twitterBranding, "app_launch_animated_launch_screen_enabled")
        // X has no Dim palette since 12.52, so its dark ones take Dim's shades as they are made.
        for ((palette, background) in listOf(themeColors to themeBackground, XColors.colors to XColors.backgroundPrimary)) {
            val fields = palette.classDef.instanceFields
            val shades = fields.filter { it.fieldType == Type.Long }.map { it.ref }
            palette.method("<init>") { paramCount(fields.size) }.after {
                whenTrue(XTheme.isDark(thisObject.field(background))) {
                    for (shade in shades) thisObject.set(shade, XTheme.dimmed(thisObject.field(shade)))
                }
            }
        }
        accentWrapper.before {
            whenTrue(XTheme.overridesAccent()) { param(0).assign(XTheme.accent()) }
        }
        // The blue badge takes X's fixed palette blue, outside the theme the accent replaces.
        verifiedBadgeTint.after {
            whenTrue(XTheme.overridesAccent()) { returnValue(XTheme.accent()) }
        }
    }
}

private val themeColorsToString = method("themeColorsToString") {
    name("toString")
    stringsStartingWith("HorizonThemeColors(")
}

internal val themeColors = classTarget("themeColors") { themeColorsToString.method.classDef }

private val themeBackground = fieldTarget("themeColors.appBackground") {
    fieldsByLabel(themeColorsToString)["appBackground"] ?: error("HorizonThemeColors has no appBackground")
}

// Takes the accent as a colors transform; the root theme and X's accent wrapper both pass through it.
private val accentTheme = method("accentTheme") {
    calls { returns(themeColors.descriptor); hasParam(themeColors.descriptor) }
    paramCount(4)
    param(2, COMPOSER)
    param(3, Type.Int)
}

// Applies the user's accent to both the theme colors and the XDS palette that X's own controls use.
private val accentWrapper = method("accentWrapper") {
    param(0, Type.Long)
    calls(accentTheme)
}

private val governmentBadge = klass("governmentBadge") { strings("GovernmentVerified") }
private val verifiedBadge = klass("verifiedBadge") {
    strings("Verified")
    implements(governmentBadge.classDef.interfaces.single())
}
private val verifiedBadgeTint = method("verifiedBadgeTint") {
    inClass(verifiedBadge)
    returns(Type.Long)
    params(COMPOSER)
}
