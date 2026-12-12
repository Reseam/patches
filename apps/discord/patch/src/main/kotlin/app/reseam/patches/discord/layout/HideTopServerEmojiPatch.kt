// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.layout

import app.reseam.discord.bindings.TopServerEmoji
import app.reseam.discord.phoenix.features.bindings.Layout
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

val hideTopServerEmoji = patch(DiscordPatchStrings.hideTopServerEmoji) {
    description(DiscordPatchStrings.hideTopServerEmojiDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionLayout, DiscordSettings.hideTopServerEmoji))

    execute {
        gate(DiscordSettings.hideTopServerEmoji) {
            phoenix(Layout.hideTopServerEmoji)
            useTopAndNewlyAddedEmojis.after {
                returnValue(TopServerEmoji.withoutTopEmojis(result))
            }
        }
    }
}

private val useTopAndNewlyAddedEmojis = function {
    name("useTopAndNewlyAddedEmojis")
    strings("useStateFromStoresObject")
    paramCount(2)
}
