// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.appearance

import app.reseam.discord.bindings.CustomThemes
import app.reseam.discord.phoenix.features.bindings.Appearance
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.discord.themes.bindings.PaletteResources
import app.reseam.discord.themes.bindings.ThemeActions
import app.reseam.discord.themes.bindings.ThemeFiles
import app.reseam.discord.themes.bindings.ThemesPackage
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.function
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.addReactPackage
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.onShown
import app.reseam.patch.settings.section
import app.reseam.patches.bundle.moduleExports
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.createMessageContent
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.core.reactPackageList
import app.reseam.patches.discord.core.settingRows
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val customThemes = patch(DiscordPatchStrings.customThemes) {
    description(DiscordPatchStrings.customThemesDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(
        discordSettings,
        section(DiscordStrings.sectionAppearance, DiscordSettings.customThemes, DiscordSettings.themes, DiscordSettings.chooseTheme, DiscordSettings.importTheme),
    )

    execute {
        onAction(DiscordSettings.themes) { ThemeActions.openThemes(activity) }
        onShown(DiscordSettings.themes) { returnValue(ThemeActions.isPhoenix(context)) }
        enabledWhile(DiscordSettings.themes, DiscordSettings.customThemes)
        listOf(DiscordSettings.chooseTheme, DiscordSettings.importTheme).forEach { action ->
            onShown(action) { whenTrue(ThemeActions.isPhoenix(context)) { returnFalse() } }
        }
        onAction(DiscordSettings.chooseTheme) { ThemeActions.chooseTheme(activity) }
        onAction(DiscordSettings.importTheme) { ThemeActions.importTheme(activity) }
        val palette = resources.names("color").filter(PALETTE_COLOR::matches).joinToString(" ")
        PaletteResources.paletteColors.implement { returnValue(string(palette)) }
        ThemeFiles.uriForFile.implement { returnValue(call(getUriForFile, param(0), param(1), param(2))) }
        gate(DiscordSettings.customThemes) {
            phoenix(Appearance.customThemes)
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
            reactPackageList.after { addReactPackage(result, ThemesPackage.addTo) }
        }
    }
}

// Discord's raw palette colors, such as primary_630.
private val PALETTE_COLOR = Regex("^[a-z_]+_\\d+$")

// Discord's build renames it.
private val getUriForFile = method("getUriForFile") {
    inClass(klass("androidx.core.content.FileProvider"))
    params(Type.Context, Type.String, "java.io.File")
    returns("android.net.Uri")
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
