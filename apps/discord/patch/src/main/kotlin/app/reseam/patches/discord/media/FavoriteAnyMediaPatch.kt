// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.media

import app.reseam.discord.bindings.FavoriteMedia
import app.reseam.discord.phoenix.features.bindings.Media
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

val favoriteAnyMedia = patch(DiscordPatchStrings.favoriteAnyMedia) {
    description(DiscordPatchStrings.favoriteAnyMediaDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionMedia, DiscordSettings.favoriteAnyMedia))

    execute {
        gate(DiscordSettings.favoriteAnyMedia) {
            phoenix(Media.favoriteAnyMedia)
            gifFavButton.after { returnValue(FavoriteMedia.GIFFavButton(param(0), result)) }
        }
    }
}

/** The media viewer's star, which Discord shows for GIFs only. */
private val gifFavButton = function {
    name("GIFFavButton")
    strings("isAnimatedImageSource", "useIsFavoriteGIF")
    paramCount(1)
}
