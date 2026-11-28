// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.media

import app.reseam.discord.phoenix.features.bindings.Media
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

val staticStickers = patch(DiscordPatchStrings.staticStickers) {
    description(DiscordPatchStrings.staticStickersDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionMedia, DiscordSettings.staticStickers))

    execute {
        gate(DiscordSettings.staticStickers) {
            phoenix(Media.staticStickers)
            shouldAnimateSticker.alwaysReturn(false)
        }
    }
}

private val shouldAnimateSticker = function {
    name("shouldAnimateSticker")
    strings("ANIMATE_ON_INTERACTION", "NEVER_ANIMATE")
    paramCount(2)
}
