// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings

val disableMessageSwipes = patch(DiscordPatchStrings.disableMessageSwipes) {
    description(DiscordPatchStrings.disableMessageSwipesDescription)
    compatibleWith(DISCORD)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.disableMessageSwipes))

    execute {
        gate(DiscordSettings.disableMessageSwipes) {
            messageSwipeActionsEnabled.alwaysReturn(false)
        }
    }
}

private val messageSwipeActionsEnabled = function {
    name("useIsMessageSwipeActionsEnabled")
    paramCount(0)
}
