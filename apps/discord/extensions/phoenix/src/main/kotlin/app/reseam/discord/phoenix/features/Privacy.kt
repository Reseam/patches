// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Privacy")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.host.Host
import app.reseam.discord.phoenix.host.Networking
import app.reseam.discord.phoenix.host.respond
import app.reseam.discord.phoenix.rest.AcknowledgeMessage
import app.reseam.discord.phoenix.rest.BulkUpdateReadStates
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.rest.TriggerTypingIndicator
import app.reseam.runtime.Export
import java.net.URI

@Export
fun blockAnalytics(gate: Gate) = gate {
    // The docs leave the analytics route out.
    Host.on(Networking.Request) { request ->
        val analytics = request.method == "POST" && URI(request.url).path.endsWith("/science")
        if (analytics) request.respond(204)
        !analytics
    }
}

@Export
fun disableIdleStatus(gate: Gate) = gate { IdleStatus }

@Export
fun hideTypingIndicator(gate: Gate) = gate {
    Rest.answer(TriggerTypingIndicator) { it.respond(204) }
}

@Export
fun localReadState(gate: Gate) = gate {
    Rest.answer(AcknowledgeMessage) { it.respond { token = null } }
    Rest.answer(BulkUpdateReadStates) { it.respond(204) }
}
