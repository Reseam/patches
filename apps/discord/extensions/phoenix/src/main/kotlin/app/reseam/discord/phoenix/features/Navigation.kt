// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilitySelected
import java.util.concurrent.atomic.AtomicBoolean

// The server the rail shows selected, followed as Phoenix draws its items. Views drawn before the rail are
// drawn again once it shows what is open.
internal object OpenServer {
    @Volatile private var selected: String? = null
    @Volatile private var awaited = false
    private val following = AtomicBoolean()

    val id: String? get() = selected ?: null.also { awaited = true }

    fun follow() {
        if (!following.compareAndSet(false, true)) return
        Phoenix.ungated {
            Views.edit(ServerItem) { shown -> if (accessibilitySelected == true) select(shown) else if (selected == shown) selected = null }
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
