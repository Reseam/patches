// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.ui.Views
import java.util.Timer
import java.util.TimerTask
import kotlin.concurrent.schedule

private const val THIRD_TAP_WAIT_MS = 650L

// A double tap on an own message replies to it, and a third tap deletes it instead.
internal class QuickActions(own: OwnMessages) {
    init {
        val timer = Timer(true)
        var reply: TimerTask? = null
        var replying: String? = null
        // The double tap's own release still arrives as a press after it.
        var release = false
        Views.on(MESSAGE_LIST, "rowDoubleTap") { list, row ->
            val id = MessageActions.messageAt(list, row)
            if (id == null || id !in own) return@on true
            reply?.cancel()
            replying = id
            release = true
            reply = timer.schedule(THIRD_TAP_WAIT_MS) {
                replying = null
                MessageActions.run(list, row, "reply")
            }
            false
        }
        Views.on(MESSAGE_LIST, "rowPress") { list, row ->
            when {
                release -> release = false
                replying != null && replying == MessageActions.messageAt(list, row) -> {
                    reply?.cancel()
                    replying = null
                    MessageActions.confirmNext()
                    MessageActions.run(list, row, "delete")
                }
            }
            true
        }
    }
}
