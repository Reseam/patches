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

val blockAnalytics = patch(DiscordPatchStrings.blockAnalytics) {
    description(DiscordPatchStrings.blockAnalyticsDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionPrivacy, DiscordSettings.blockAnalytics))

    execute {
        gate(DiscordSettings.blockAnalytics) {
            phoenix(Privacy.blockAnalytics)
            handleTrack.alwaysReturn()
        }
    }
}

private val handleTrack = function {
    name("handleTrack")
    strings("event", "properties", "fingerprint", "isDeveloper")
    paramCount(1)
}
