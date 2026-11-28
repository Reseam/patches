// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.phoenix

import app.reseam.discord.phoenix.bridge.bindings.PhoenixBridge
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD

val logPhoenixBridge = patch(DiscordPatchStrings.logPhoenixBridge) {
    description(DiscordPatchStrings.logPhoenixBridgeDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    enabledByDefault(false)

    execute {
        appEntry { PhoenixBridge.log() }
    }
}

