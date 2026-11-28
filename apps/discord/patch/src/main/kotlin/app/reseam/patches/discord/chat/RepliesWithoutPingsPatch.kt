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

val repliesWithoutPings = patch(DiscordPatchStrings.repliesWithoutPings) {
    description(DiscordPatchStrings.repliesWithoutPingsDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.repliesWithoutPings))

    execute {
        gate(DiscordSettings.repliesWithoutPings) {
            phoenix(Chat.repliesWithoutPings)
            createPendingReply.setArgument(0, "shouldMention", false)
            createPendingReply.setArgument(0, "showMentionToggle", true)
        }
    }
}

private val createPendingReply = function {
    name("createPendingReply")
    strings("shouldMention", "showMentionToggle", "dispatch")
    paramCount(1)
}
