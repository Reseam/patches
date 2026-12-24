// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.ui.Copy
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityId
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.copy
import app.reseam.discord.phoenix.ui.hidden
import app.reseam.discord.phoenix.ui.text
import app.reseam.discord.phoenix.ui.uri
import app.reseam.discord.phoenix.ui.view

private val COPY_TEXT = view { accessibilityId("message.actions.copy_text") }
private val ACTION_GROUP = view { child(COPY_TEXT) }
private val ACTION_SEPARATOR = view { follows(MessageAction.match) }
private val ACTION_GROUPS = view { child(ACTION_GROUP) }
private val MESSAGE_SHEET = view { kind("sheet"); contains(MessageAction.match) }

internal class MenuRow(val id: String, val label: String, val icon: String)

// Groups of rows of our own after the message menu's, made from the rows of the group holding Copy Text. A
// copy can only be its parent's last child, so each group comes after Discord's.
internal object MessageMenu {
    @Volatile private var pressed: String? = null

    // Any list's long press opens a menu, and in a chat so does one on media or text inside a row, so each
    // names the message it is about, or none.
    init {
        GivenMessages.follow()
        Phoenix.ungated {
            Views.on(view { on("rowLongPress") }, "rowLongPress") { list, row ->
                pressed = MessageActions.messageAt(list, row)
                true
            }
            Views.on(view { on("longPress"); within(MESSAGE_ROW) }, "longPress") { view, _ ->
                pressed = view.ancestors.firstOrNull { it.accessibilityId == MESSAGE_ROW_ID }?.let(ChatRows::messageOf)
                true
            }
        }
    }

    /** A group of the rows [rows] gives for the message whose menu is open, or none for null. */
    fun group(rows: (message: String) -> List<MenuRow>?) {
        Views.append(ACTION_GROUPS) { groups -> pressed?.let(rows)?.let { group(groups, it) } }
    }

    /** Runs [action] for the menu's message when the row [id] is pressed, then closes the menu. */
    fun onPress(id: String, action: (message: String) -> Unit) {
        Views.on(view { accessibilityId(id) }, "press") { _, _ ->
            pressed?.let(action)
            Views.all(MESSAGE_SHEET).forEach { Views.send(it, "dismiss") }
            Views.refresh()
            false
        }
    }

    private fun group(groups: View, rows: List<MenuRow>): Copy? {
        val group = groups.find(ACTION_GROUP) ?: return null
        val row = group.find(COPY_TEXT)!!
        val separator = groups.find(ACTION_SEPARATOR)!!
        return copy(
            group,
            rows.flatMapIndexed { index, menuRow ->
                listOfNotNull(
                    // Hide message menu items hides the source when the rows after it are hidden.
                    copy(separator) { edit(separator) { hidden = false } }.takeIf { index > 0 },
                    copy(row) {
                        edit(row) {
                            accessibilityId = menuRow.id
                            accessibilityLabel = menuRow.label
                            if (index > 0) followingRow()
                            if (index == rows.lastIndex) lastRow()
                        }
                        edit(IMAGE) { uri = iconUri(menuRow.icon) }
                        edit(TEXT) { text = menuRow.label }
                    },
                )
            },
        )
    }
}
