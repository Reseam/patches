// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.media

import app.reseam.discord.bindings.OriginalMedia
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

val uploadOriginalMedia = patch(DiscordPatchStrings.uploadOriginalMedia) {
    description(DiscordPatchStrings.uploadOriginalMediaDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionMedia, DiscordSettings.uploadOriginalMedia))

    execute {
        gate(DiscordSettings.uploadOriginalMedia) {
            phoenix(Media.uploadOriginalMedia)
            mediaManager.before {
                whenTrue(OriginalMedia.asksToCompress(param(2))) {
                    returnValue(OriginalMedia.mediaManager(param(0), param(1), param(2)))
                }
            }
        }
    }
}

/** Has the native media module prepare a picked file, called with its method, the file's URI and options. */
private val mediaManager = function {
    name("mediaManager")
    paramCount(0)
}
