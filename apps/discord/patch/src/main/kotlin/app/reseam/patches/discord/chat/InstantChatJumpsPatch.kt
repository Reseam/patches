// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.InstantChatJumps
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

val instantChatJumps = patch(DiscordPatchStrings.instantChatJumps) {
    description(DiscordPatchStrings.instantChatJumpsDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.instantChatJumps))

    execute {
        gate(DiscordSettings.instantChatJumps) {
            phoenix(Chat.instantChatJumps)
            computeScrollData.after { returnValue(InstantChatJumps.instant(result)) }
            scrollToRow.setArgument(2, "animated", false)
        }
    }
}

/** Where to scroll once rows that hold the message are loaded. */
private val computeScrollData = function {
    name("computeScrollData")
    paramCount(1)
}

/** Scrolls to a message the chat already shows. */
private val scrollToRow = function {
    name("scrollTo")
    strings("DCDChatManager", "highlight")
    paramCount(3)
}
