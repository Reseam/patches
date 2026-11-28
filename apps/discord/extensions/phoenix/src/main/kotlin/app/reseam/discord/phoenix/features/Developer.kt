// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Developer")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.discord.UserFlags
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.runtime.Export

// Phoenix opens its developer tools to staff, so this phone sees its own user as staff.
@Export
fun developerMenu(gate: Gate) = gate {
    Gateway.edit(Ready) { ready -> ready.user.flags = ready.user.flags or UserFlags.STAFF }
}
