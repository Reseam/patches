// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.premium

import app.reseam.discord.bindings.LocalThemes
import app.reseam.discord.phoenix.features.bindings.Premium
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val localThemes = patch(DiscordPatchStrings.localThemes) {
    description(DiscordPatchStrings.localThemesDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionNitro, DiscordSettings.localThemes))

    execute {
        gate(DiscordSettings.localThemes) {
            phoenix(Premium.localThemes)
            canUseClientThemes.alwaysReturn(true)
            isPreview.alwaysReturn(false)
            initialize.setArgument(0, "canUseClientThemes", true)
            themePicker.before { param(0).assign(LocalThemes.withoutPreview(param(0))) }
            selectivelySyncedUpdate.before { param(0).assign(LocalThemes.withLocalAppearance(param(0))) }
        }
    }
}

private val canUseClientThemes = function {
    name("canUseClientThemes")
    strings("CLIENT_THEMES", "canUserUse")
    paramCount(1)
}

private val initialize = function {
    name("initialize")
    strings("canUseClientThemes", "gradientPresetId", "syncWith")
    paramCount(1)
}

// A getter that references no strings, so its name and parameter count identify it.
private val isPreview = function {
    name("isPreview")
    paramCount(0)
}

private val themePicker = function {
    name("ThemePicker")
    strings("CLIENT_THEMES_THEME_SELECTOR", "themeSelector", "isPreview")
    paramCount(1)
}

private val selectivelySyncedUpdate = function {
    name("handleSelectivelySyncedUserSettingsUpdate")
    strings("changes", "shouldSync", "settings")
    paramCount(1)
}
