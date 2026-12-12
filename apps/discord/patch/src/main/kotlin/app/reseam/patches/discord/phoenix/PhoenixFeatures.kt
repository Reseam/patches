// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.phoenix

import app.reseam.discord.phoenix.bridge.bindings.PhoenixBridge
import app.reseam.patch.ExtMethod
import app.reseam.patch.appEntry
import app.reseam.patch.settings.GateScope

/** Starts the Phoenix [feature] while this gate's setting is on, passing [arguments] after the gate. Requires [phoenixRuntime]. */
fun GateScope.phoenix(feature: ExtMethod, vararg arguments: String) = appEntry {
    feature(PhoenixBridge.gate(string(setting.key), bool(setting.default)), *arguments.map(::string).toTypedArray())
}
