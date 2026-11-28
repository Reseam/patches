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

val betterVideoQuality = patch(DiscordPatchStrings.betterVideoQuality) {
    description(DiscordPatchStrings.betterVideoQualityDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionMedia, DiscordSettings.betterVideoQuality))

    execute {
        gate(DiscordSettings.betterVideoQuality) {
            phoenix(Media.betterVideoQuality)
            canUseHighVideoUploadQuality.alwaysReturn(true)
        }
    }
}

private val canUseHighVideoUploadQuality = function {
    name("canUseHighVideoUploadQuality")
    strings("INCREASED_VIDEO_UPLOAD_QUALITY", "canUserUse")
    paramCount(1)
}
