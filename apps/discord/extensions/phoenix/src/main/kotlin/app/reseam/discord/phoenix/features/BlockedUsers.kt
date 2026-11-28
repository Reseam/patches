// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.discord.RelationshipType
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.discord.phoenix.gateway.RelationshipAdd
import app.reseam.discord.phoenix.gateway.RelationshipRemove
import app.reseam.discord.phoenix.gateway.RelationshipUpdate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

// Users the account blocked or ignored, followed while their features are off too, so turning one on applies at once.
internal object BlockedUsers {
    private val users = ConcurrentHashMap.newKeySet<String>()
    private val following = AtomicBoolean()

    val any get() = users.isNotEmpty()

    operator fun contains(user: String) = user in users

    fun follow() {
        if (!following.compareAndSet(false, true)) return
        Phoenix.ungated {
            Gateway.edit(Ready) { ready ->
                users.clear()
                ready.relationships.forEach { track(it.id, it.type, it.userIgnored) }
            }
            Gateway.edit(RelationshipAdd) { track(it.id, it.type, it.userIgnored) }
            Gateway.edit(RelationshipUpdate) { track(it.id, it.type, it.userIgnored) }
            Gateway.edit(RelationshipRemove) { users -= it.id }
        }
    }

    private fun track(id: String, type: RelationshipType, ignored: Boolean) {
        if (type == RelationshipType.BLOCKED || ignored) users += id else users -= id
    }
}
