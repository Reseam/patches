// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.privacy

import app.reseam.discord.phoenix.features.bindings.Privacy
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

val hideTypingIndicator = patch(DiscordPatchStrings.hideTypingIndicator) {
    description(DiscordPatchStrings.hideTypingIndicatorDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionPrivacy, DiscordSettings.hideTypingIndicator))

    execute {
        gate(DiscordSettings.hideTypingIndicator) {
            phoenix(Privacy.hideTypingIndicator)
            handleTypingStartLocal.alwaysReturn(false)
            sendTyping.alwaysReturn()
        }
    }
}

private val handleTypingStartLocal = function {
    name("handleTypingStartLocal")
    strings("FAKE_PLACEHOLDER_PRIVATE_CHANNEL_ID", "prevSend")
    paramCount(1)
}

private val sendTyping = function {
    name("")
    strings("TYPING", "HTTP", "timeout")
    paramCount(0)
}
