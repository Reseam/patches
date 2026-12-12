// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.discord.User
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.discord.phoenix.gateway.UserUpdate
import app.reseam.discord.phoenix.rest.GetCurrentUser
import app.reseam.discord.phoenix.rest.Rest
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

// Grants only the perk bits of the enabled features and leaves the premium type alone, so every other
// Nitro feature stays locked and shows no upsell.
internal object LocalNitro {
    const val STREAM_MID_QUALITY = 9
    const val STREAM_HIGH_QUALITY = 10
    const val CLIENT_THEMES = 17

    private class Grant(val gate: Gate, val perks: IntArray)

    private val grants = CopyOnWriteArrayList<Grant>()
    private val installed = AtomicBoolean()

    fun enableFor(gate: Gate, vararg perks: Int) {
        grants += Grant(gate, perks)
        if (!installed.compareAndSet(false, true)) return
        Phoenix.ungated {
            Gateway.edit(Ready) { grant(it.user) }
            Gateway.edit(UserUpdate) { grant(it) }
            Rest.onResponse(GetCurrentUser) { grant(it.body) }
        }
    }

    private fun grant(user: User) {
        val store = user.json.optJSONObject("perks") ?: return
        val words = store.optJSONArray("active_perks_bitmask") ?: return
        val config = store.optJSONObject("config_by_perk")
        for (grant in grants) {
            if (!grant.gate.enabled) continue
            for (perk in grant.perks) {
                val index = perk / 64
                while (words.length() <= index) words.put(0L)
                words.put(index, words.getLong(index) or (1L shl (perk % 64)))
                // A promotion can grant a perk limited to one option, which would keep the rest locked.
                config?.remove(perk.toString())
            }
        }
    }
}
