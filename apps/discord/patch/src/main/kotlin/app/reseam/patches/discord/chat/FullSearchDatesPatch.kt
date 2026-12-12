// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.Timestamps
import app.reseam.discord.phoenix.features.bindings.Search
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

val fullSearchDates = patch(DiscordPatchStrings.fullSearchDates) {
    description(DiscordPatchStrings.fullSearchDatesDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.fullSearchDates))

    execute {
        gate(DiscordSettings.fullSearchDates) {
            phoenix(Search.fullSearchDates)
            useSearchMessageTimestamp.after {
                returnValue(Timestamps.withFullDate(result, param(0), param(1)))
            }
        }
    }
}

private val useSearchMessageTimestamp = function {
    name("useSearchMessageTimestamp")
    paramCount(2)
}
