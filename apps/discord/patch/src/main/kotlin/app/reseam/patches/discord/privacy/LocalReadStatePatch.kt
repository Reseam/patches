// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.privacy

import app.reseam.discord.bindings.ReadState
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

val localReadState = patch(DiscordPatchStrings.localReadState) {
    description(DiscordPatchStrings.localReadStateDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionPrivacy, DiscordSettings.localReadState))

    execute {
        gate(DiscordSettings.localReadState) {
            phoenix(Privacy.localReadState)
            ack.before { param(0).assign(ReadState.localAck(param(0))) }
            handleBulkAck.before { param(0).assign(ReadState.localBulkAck(param(0))) }
        }
    }
}

private val ack = function {
    name("ack")
    strings("outgoingAckTimer", "_shouldAck", "local")
    paramCount(1)
}

private val handleBulkAck = function {
    name("handleBulkAck")
    strings("channels", "context", "onFinished")
    paramCount(1)
}
