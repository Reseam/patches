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

val disableIdleStatus = patch(DiscordPatchStrings.disableIdleStatus) {
    description(DiscordPatchStrings.disableIdleStatusDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionPrivacy, DiscordSettings.disableIdleStatus))

    execute {
        gate(DiscordSettings.disableIdleStatus) {
            phoenix(Privacy.disableIdleStatus)
            getIdleSince.alwaysReturnNull()
        }
    }
}

/** When the user went idle, which an online status shows as Idle. Notifications follow `isAFK`, which stays. */
private val getIdleSince = function {
    name("getIdleSince")
    paramCount(0)
}
