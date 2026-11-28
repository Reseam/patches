// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.phoenix.features.bindings.Chat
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

val showBlockedMessages = patch(DiscordPatchStrings.showBlockedMessages) {
    description(DiscordPatchStrings.showBlockedMessagesDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.showBlockedMessages))

    execute {
        gate(DiscordSettings.showBlockedMessages) {
            phoenix(Chat.showBlockedMessages)
            isBlockedForMessage.alwaysReturn(false)
        }
    }
}

private val isBlockedForMessage = function {
    name("isBlockedForMessage")
    strings("interactionMetadata", "interaction_metadata", "BLOCKED")
    paramCount(1)
}
