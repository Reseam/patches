// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.BlockedMessages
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

val hideBlockedMessages = patch(DiscordPatchStrings.hideBlockedMessages) {
    description(DiscordPatchStrings.hideBlockedMessagesDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.hideBlockedMessages))

    execute {
        gate(DiscordSettings.hideBlockedMessages) {
            phoenix(Chat.hideBlockedMessages)
            createRow.before {
                whenTrue(BlockedMessages.isBlockedGroup(param(0))) { returnUndefined() }
            }
        }
    }
}

private val createRow = function {
    name("createRow")
    strings("rowIndex", "MESSAGE")
    paramCount(1)
}
