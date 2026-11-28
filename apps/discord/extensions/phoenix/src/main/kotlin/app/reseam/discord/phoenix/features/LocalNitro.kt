// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.discord.PremiumType
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

// Phoenix decides each Nitro feature from the account's premium type, which arrives in READY. Reading
// the account as Nitro unlocks those features on this device, the way the client does for a Nitro
// account, without the gate for each one living in the native app.
internal object LocalNitro {
    private val gates = CopyOnWriteArrayList<Gate>()
    private val installed = AtomicBoolean()

    fun enableFor(gate: Gate) {
        gates += gate
        if (!installed.compareAndSet(false, true)) return
        Phoenix.ungated {
            Gateway.edit(Ready) {
                if (gates.any(Gate::enabled)) {
                    it.user.premium = true
                    it.user.premiumType = PremiumType.TIER_2
                }
            }
        }
    }
}
