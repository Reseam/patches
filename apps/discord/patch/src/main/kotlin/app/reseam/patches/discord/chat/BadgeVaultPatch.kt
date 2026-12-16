// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.badgevault.bindings.BadgeVaultPackage
import app.reseam.discord.bindings.BadgeVault
import app.reseam.discord.phoenix.features.bindings.Chat
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.addReactPackage
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.core.reactPackageList
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val badgeVault = patch(DiscordPatchStrings.badgeVault) {
    description(DiscordPatchStrings.badgeVaultDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.badgeVault))

    execute {
        gate(DiscordSettings.badgeVault) {
            phoenix(Chat.badgeVault)
            reactPackageList.after { addReactPackage(result, BadgeVaultPackage.addTo) }
            profileBadgeRows.before { param(0).assign(BadgeVault.addVaultBadges(param(0))) }
        }
    }
}

/** The badges under a profile's name. */
private val profileBadgeRows = function {
    name("ProfileBadgeRows")
    strings("catalogBadges", "canOpenBadgeDirectory")
    paramCount(1)
}
