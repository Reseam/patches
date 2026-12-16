// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.media

import app.reseam.discord.bindings.Giphy
import app.reseam.discord.giphy.bindings.GiphyPackage
import app.reseam.discord.phoenix.features.bindings.Media
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.addReactPackage
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.core.reactPackageList
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

// The picker's categories stay Discord's: opening one searches for its name.
val giphySearch = patch(DiscordPatchStrings.giphySearch) {
    description(DiscordPatchStrings.giphySearchDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionMedia, DiscordSettings.giphySearch))

    execute {
        gate(DiscordSettings.giphySearch) {
            phoenix(Media.giphySearch)
            reactPackageList.after { addReactPackage(result, GiphyPackage.addTo) }
            makeRequest.before {
                whenTrue(Giphy.listsGifs(param(1))) { returnValue(Giphy.makeRequest(param(0), param(1))) }
            }
            getSearchPlaceholder.after { returnValue(Giphy.getSearchPlaceholder(result)) }
        }
    }
}

/** Sends every request to Discord's API, called with its method and options. */
private val makeRequest = function {
    name("makeRequest")
    strings("HTTP ", " initiated here")
    paramCount(3)
}

/** The GIF search field's hint. The emoji picker's function of this name takes parameters. */
private val getSearchPlaceholder = function {
    name("getSearchPlaceholder")
    paramCount(0)
}
