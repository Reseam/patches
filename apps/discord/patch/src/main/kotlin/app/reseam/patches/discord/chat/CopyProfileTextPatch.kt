// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.CopyProfileText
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

val copyProfileText = patch(DiscordPatchStrings.copyProfileText) {
    description(DiscordPatchStrings.copyProfileTextDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.copyProfileText))

    execute {
        gate(DiscordSettings.copyProfileText) {
            phoenix(Chat.copyProfileText)
            bio.after { returnValue(CopyProfileText.Bio(result, param(0))) }
            userProfileCustomStatusBubble.after { returnValue(CopyProfileText.UserProfileCustomStatusBubble(result, param(0))) }
        }
    }
}

private val bio = function {
    name("Bio")
    strings("getPreviewBio", "lineClamp")
    paramCount(1)
}

private val userProfileCustomStatusBubble = function {
    name("UserProfileCustomStatusBubble")
    strings("onPressTruncatedStatus", "customStatusActivity")
    paramCount(1)
}
