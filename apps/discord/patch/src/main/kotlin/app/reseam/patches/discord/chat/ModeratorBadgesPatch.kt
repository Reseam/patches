// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.ModeratorBadges
import app.reseam.discord.phoenix.features.bindings.Chat
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val moderatorBadges = patch(DiscordPatchStrings.moderatorBadges) {
    description(DiscordPatchStrings.moderatorBadgesDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.moderatorBadges))

    execute {
        gate(DiscordSettings.moderatorBadges) {
            phoenix(Chat.moderatorBadges)
            getTagProperties.after {
                returnValue(ModeratorBadges.withStaffTag(result, param(0)))
            }
        }
    }
}

/** The tag shown after an author's name in chat, such as the bot tag. */
private val getTagProperties = function {
    name("getTagProperties")
    strings("isVerifiedBot", "BOT_TAG_SERVER_TYPE", "opTagBackgroundColor")
    paramCount(1)
}
