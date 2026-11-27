// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.appearance

import app.reseam.discord.bindings.CustomThemes
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.discord.themes.bindings.ThemesPackage
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.function
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.bundle.moduleExports
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.createMessageContent
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.core.reactPackageList
import app.reseam.patches.discord.core.settingRows

val customThemes = patch(DiscordPatchStrings.customThemes) {
    description(DiscordPatchStrings.customThemesDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules)
    settings(discordSettings, section(DiscordStrings.sectionAppearance, DiscordSettings.customThemes))

    execute {
        gate(DiscordSettings.customThemes) {
            colorTokensModule.after { CustomThemes.tokensLoaded(moduleExports) }
            colorExperimentsModule.after { CustomThemes.experimentsLoaded(moduleExports) }
            rootThemeContextProvider.before { param(0).assign(CustomThemes.useThemeContextProps(param(0))) }
            semanticColorContext.after { returnValue(CustomThemes.withThemeVariants(result)) }
            createNativeStyleProperties.after { returnValue(CustomThemes.keyedByTheme(result)) }
            resolveTheme.before {
                val base = CustomThemes.shownBase()
                whenNotNull(base) { returnValue(base) }
            }
            useColorThemeBackground.after { returnValue(CustomThemes.useThemeBackground(result)) }
            getCustomBackgroundGradient.before {
                whenTrue(CustomThemes.isThemeShown()) { returnValue(CustomThemes.shownBackground()) }
            }
            gradientPreset.before { whenTrue(CustomThemes.isThemeShown()) { returnUndefined() } }
            useActiveThemeType.after { returnValue(CustomThemes.useThemeType(result)) }
            useCustomThemeDisplaySettings.after {
                returnValue(CustomThemes.useDisplaySettings(result, param(0)))
            }
            useRoutedActiveGuildTheme.after { returnValue(CustomThemes.useGuildTheme(result)) }
            settingRows.after { CustomThemes.addThemeRows(moduleExports) }
            appearanceSettings.after { returnValue(CustomThemes.withThemesRow(result)) }
            createMessageContent.before { param(0).assign(CustomThemes.withSharedTheme(param(0))) }
            formatSharedClientThemeData.after {
                returnValue(CustomThemes.withSharedThemeHeading(result, param(0)))
            }
            handleTapPreviewSharedClientTheme.before {
                whenTrue(CustomThemes.previewSharedTheme(param(0))) { returnUndefined() }
            }
            reactPackageList.after { ThemesPackage.addTo(result) }
        }
        val packageInterface = reactPackageInterface.owner
        val themesPackage = klass("app.reseam.discord.themes.ThemesPackage").classDef
        if (packageInterface !in themesPackage.interfaces) themesPackage.addInterface(packageInterface)
    }
}

private val reactPackageInterface =
    method("ReactPackage.createViewManagers") {
        name("createViewManagers")
        params("com.facebook.react.bridge.ReactApplicationContext")
        returns(Type.List)
        flags(AccessFlags.ABSTRACT)
    }

private val colorTokensModule = function {
    name("")
    strings("../discord_common/js/packages/tokens/native.tsx")
    paramCount(7)
}

private val colorExperimentsModule = function {
    name("")
    strings("../discord_common/js/packages/tokens/colors/generated/native/experiment-definitions.tsx")
    paramCount(7)
}

private val rootThemeContextProvider = function {
    name("RootThemeContextProvider")
    strings("reduceAdaptiveTheme", "ThemeContext")
    paramCount(1)
}

private val semanticColorContext = function {
    name("getSemanticColorContextFromThemeContext")
    paramCount(1)
}

private val createNativeStyleProperties = function {
    name("createNativeStyleProperties")
    paramCount(1)
}

private val resolveTheme = function {
    name("resolveTheme")
    strings("getPreviewTheme", "resolveThemeWithCustomSettings")
    paramCount(2)
}

private val useColorThemeBackground = function {
    name("useColorThemeBackground")
    paramCount(0)
}

private val getCustomBackgroundGradient = function {
    name("getCustomBackgroundGradient")
    paramCount(0)
}

private val gradientPreset = function {
    name("gradientPreset")
    paramCount(0)
}

private val useActiveThemeType = function {
    name("useActiveThemeType")
    paramCount(0)
}

private val useCustomThemeDisplaySettings = function {
    name("useCustomThemeDisplaySettings")
    paramCount(1)
}

private val useRoutedActiveGuildTheme = function {
    name("useRoutedActiveGuildTheme")
    paramCount(0)
}

private val appearanceSettings = function {
    name("")
    strings("SAME_AS_DEVICE_THEME", "APPEARANCE_THEME_PICKER", "DMS_HAPPENING_NOW_CARDS")
    paramCount(0)
}

private val formatSharedClientThemeData = function {
    name("formatSharedClientThemeData")
    strings("sharedClientTheme")
    paramCount(3)
}

private val handleTapPreviewSharedClientTheme = function {
    name("handleTapPreviewSharedClientTheme")
    strings("custom-theme-preview")
    paramCount(1)
}
