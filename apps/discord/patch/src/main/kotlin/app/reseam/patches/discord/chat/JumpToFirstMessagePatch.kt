// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.FirstMessage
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

val jumpToFirstMessage = patch(DiscordPatchStrings.jumpToFirstMessage) {
    description(DiscordPatchStrings.jumpToFirstMessageDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.jumpToFirstMessage))

    execute {
        gate(DiscordSettings.jumpToFirstMessage) {
            phoenix(Chat.jumpToFirstMessage)
            jumpToPresentButton.after {
                returnValue(FirstMessage.withFirstMessageButton(result, param(0)))
            }
        }
    }
}

/** The arrow shown at the bottom of a chat scrolled away from the newest messages. */
private val jumpToPresentButton = function {
    name("JumpToPresentButton")
    strings("onJumpToPresent", "MemoedVoicePanelDismissChatButton")
    paramCount(1)
}
