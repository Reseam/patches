// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.WireValue
import app.reseam.discord.phoenix.int
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.ViewProps.IntOrString
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.field
import app.reseam.discord.phoenix.ui.record
import app.reseam.discord.phoenix.ui.value
import app.reseam.discord.phoenix.wire
import java.util.concurrent.ConcurrentHashMap

// Writes into the message box the way Discord takes pasted text, which says itself where it goes.
internal object Pasting {
    private class Cursor(val start: Int, val end: Int)

    private val cursors = ConcurrentHashMap<Int, Cursor>()

    init {
        Phoenix.ungated {
            Views.on(COMPOSER, "selectionChange") { composer, at ->
                cursors[composer.id] = Cursor(at.number("start"), at.number("end"))
                true
            }
        }
    }

    /** Pastes [text] into the box of the chat [picked] is in. A chat opened over another keeps the other's box alive. */
    fun paste(picked: View, text: String) {
        val composer = picked.ancestors.firstNotNullOf { it.find(COMPOSER) }
        val at = cursors[composer.id] ?: (composer.value as? IntOrString.String)?.value.orEmpty().length.let { Cursor(it, it) }
        Views.send(composer, "pasteText", record("text" to wire(text), "start" to wire(at.start), "end" to wire(at.end)))
    }

    private fun WireValue.number(name: String) = field(name)!!.int()
}
