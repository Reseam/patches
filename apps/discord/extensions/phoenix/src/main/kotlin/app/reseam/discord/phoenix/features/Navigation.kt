// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.ui.KeyedIds
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilitySelected
import java.util.concurrent.atomic.AtomicBoolean

// What the navigation shows selected, followed as Phoenix draws its items. Views drawn before the
// navigation are drawn again once it shows what is open.
internal class Selected(private val items: KeyedIds) {
    @Volatile private var selected: String? = null
    @Volatile private var awaited = false
    private val following = AtomicBoolean()

    val id: String? get() = selected ?: null.also { awaited = true }

    fun follow() {
        if (!following.compareAndSet(false, true)) return
        Phoenix.ungated {
            Views.edit(items) { shown -> if (accessibilitySelected == true) select(shown) else if (selected == shown) selected = null }
        }
    }

    private fun select(id: String) {
        selected = id
        if (awaited) {
            awaited = false
            Views.refresh()
        }
    }
}

internal val OpenServer = Selected(ServerItem)

internal val OpenChannel = Selected(ChannelItem)
