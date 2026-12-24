// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import android.os.SystemClock
import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.WireValue
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.discord.phoenix.int
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.field
import app.reseam.discord.phoenix.ui.view
import java.util.concurrent.ConcurrentHashMap

// A Delete row opens its confirmation at once, so a confirmation opening this soon after is the one it asked for.
private const val CONFIRMATION_DELAY_MS = 3000L

// The confirmation's preview names its message, a batch after the alert itself.
private val PREVIEWED = MessageTimestamp.match

// Runs Discord's own message actions the way the user would: a long press on a row opens its sheet, the
// action is pressed once it shows, and the confirmation it opens is accepted unseen.
internal object MessageActions {
    @Volatile private var pending: String? = null
    @Volatile private var confirming = false
    @Volatile private var deletePressedAt = 0L
    private val deletions = ConcurrentHashMap.newKeySet<Int>()

    init {
        Phoenix.ungated {
            Views.on(view { accessibilityId(MessageAction.id("delete")) }, "press") { _, _ ->
                deletePressedAt = SystemClock.uptimeMillis()
                true
            }
            // A menu the user opens isn't the one an earlier action asked for.
            listOf("rowLongPress", "longPress").forEach { press ->
                Views.on(view { on(press) }, press) { _, _ ->
                    pending = null
                    confirming = false
                    true
                }
            }
            Views.edit(CONFIRMATION) {
                if (SystemClock.uptimeMillis() - deletePressedAt < CONFIRMATION_DELAY_MS) deletions += id
                else if (id !in deletions) confirming = false
                deletePressedAt = 0L
            }
            Views.edit(MessageAction) { action ->
                if (action != pending) return@edit
                pending = null
                Views.emit(this, "press")
            }
            acceptAlerts(CONFIRMATION, ready = PREVIEWED) { confirming.also { confirming = false } }
        }
    }

    fun run(list: View, row: WireValue, action: String, confirm: Boolean = false) {
        Views.emit(list, "rowLongPress", row)
        pending = action
        confirming = confirm
    }

    fun confirmNext() {
        confirming = true
    }

    /**
     * Lets [take] carry out a confirmed message delete in place of Phoenix, given the message its preview
     * shows and the confirmation's other action, which closes it. [take] returns false once it has.
     */
    fun onDeleteConfirmed(take: (message: String, close: View) -> Boolean) {
        Views.on(view { matching(AlertAction.match); first(); within(CONFIRMATION) }, "press") { yes, _ ->
            val alert = yes.ancestors.firstOrNull { it.id in deletions } ?: return@on true
            val message = alert.find(PREVIEWED)?.let(MessageTimestamp::keyOf) ?: return@on true
            deletions -= alert.id
            take(message, yes.next!!)
        }
    }

    fun messageAt(list: View, row: WireValue): String? = list.row(row.field("index")!!.int())?.let(ChatRows::messageOf)
}

// Tracked from data, since a row doesn't say whose message it holds. Messages load before READY names
// the account, so authors are compared when asked.
internal class OwnMessages {
    @Volatile private var me: String? = null
    private val authors = MessageData { it.author.id }

    init {
        Gateway.edit(Ready) { me = it.user.id }
    }

    operator fun contains(id: String) = me != null && authors[id] == me
}
