// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.WireValue
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.discord.phoenix.int
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.field
import java.util.concurrent.ConcurrentHashMap

// Runs Discord's own message actions: a long press on a row opens its sheet, the action is pressed
// once it shows, and a confirmation it opens is accepted with its first, primary button.
internal object MessageActions {
    @Volatile private var pending: String? = null
    @Volatile private var confirming = false

    init {
        Phoenix.ungated {
            Views.edit(MessageAction) { action ->
                if (action != pending) return@edit
                pending = null
                Views.send(this, "press")
            }
            Views.edit(AlertAction) {
                if (!confirming || previous != null) return@edit
                confirming = false
                Views.send(this, "press")
            }
        }
    }

    fun run(list: View, row: WireValue, action: String) {
        pending = action
        Views.send(list, "rowLongPress", row)
    }

    fun confirmNext() {
        confirming = true
    }

    fun messageAt(list: View, row: WireValue): String? =
        list.row(row.field("index")!!.int())?.find(MessageContent.match)?.let(MessageContent::keyOf)
}

// Tracked from data, since a row doesn't say whose message it holds.
internal class OwnMessages {
    @Volatile private var me: String? = null
    private val ids = ConcurrentHashMap.newKeySet<String>()

    init {
        Gateway.edit(Ready) { me = it.user.id }
        Messages.edit { if (it.author.id == me) ids += it.id }
    }

    operator fun contains(id: String) = id in ids
}
