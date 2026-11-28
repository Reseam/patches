// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.developer

import app.reseam.discord.bindings.DeveloperMenu
import app.reseam.discord.phoenix.features.bindings.Developer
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

val developerMenu = patch(DiscordPatchStrings.developerMenu) {
    description(DiscordPatchStrings.developerMenuDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionDeveloper, DiscordSettings.developerMenu))

    execute {
        gate(DiscordSettings.developerMenu) {
            phoenix(Developer.developerMenu)
            createPressable.before { param(0).assign(DeveloperMenu.withDevTools(param(0))) }
        }
    }
}

private val createPressable = function {
    name("createPressable")
    strings("PRESSABLE")
    paramCount(1)
}
