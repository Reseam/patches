// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.phoenix

import app.reseam.discord.phoenix.bindings.PhoenixBridge
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD

val logPhoenixBridge = patch(DiscordPatchStrings.logPhoenixBridge) {
    description(DiscordPatchStrings.logPhoenixBridgeDescription)
    compatibleWith(DISCORD)
    enabledByDefault(false)

    execute {
        applyOpsConsumer.before { PhoenixBridge.onApplyOps(param(0), param(1)) }
        guestHostInvoke.before { PhoenixBridge.onInvoke(param(0)) }
    }
}

// GuestHost.applyOps and WasmRuntime.nativeDispatch are native, so the hooks sit on their Java side.
private val guestHostInvoke = klass("com.discord.nativeapp.bridge.GuestHost").method("invoke") {
    params("[B")
    returns("[B")
}

private val applyOpsConsumer = method("applyOpsConsumer") {
    strings("view wire version ")
    params("[B", Type.Int)
    returns(Type.Void)
}
