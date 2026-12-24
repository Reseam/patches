// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.host.Host
import app.reseam.discord.phoenix.host.event.Link
import app.reseam.discord.phoenix.rest.ListMessages
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.ViewProps.FloatOrString
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.absolute
import app.reseam.discord.phoenix.ui.accessibilityId
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.direction
import app.reseam.discord.phoenix.ui.gravity
import app.reseam.discord.phoenix.ui.height
import app.reseam.discord.phoenix.ui.justify
import app.reseam.discord.phoenix.ui.margin
import app.reseam.discord.phoenix.ui.uri
import app.reseam.discord.phoenix.ui.view

private const val FIRST_MESSAGE = "reseam.first-message"
private const val BUTTON_GAP = 8f
private val ARROW_DOWN = icon("ic_mana_arrow_large_down")
private val JUMP_TO_PRESENT = view { accessibilityId("floating-nav-slot"); contains(ARROW_DOWN) }
private val NAV_BUTTON = view { on("press"); within(JUMP_TO_PRESENT) }

// Above Discord's Jump To Present, in the same slot, a copy that opens the link to the chat's
// first message. When Discord can't name it, the chat's own id is as old and opens the messages around it.
internal object JumpToFirstMessage {
    init {
        OpenChat.follow()
        // The slot overlays the chat through a negative top margin, so growing it upward takes no room.
        Views.edit(JUMP_TO_PRESENT) {
            val buttonHeight = find(NAV_BUTTON)?.height as? FloatOrString.Float ?: return@edit
            val slot = buttonHeight.value * 2 + BUTTON_GAP
            margin = margin?.let { it.copy(top = -(slot + it.bottom)) }
            height = FloatOrString.Float(slot)
            direction = "column"
            justify = "end"
        }
        // A copy of the button goes with it when Phoenix takes the button away.
        Views.clone(view { matching(NAV_BUTTON); child(ARROW_DOWN) }) { button ->
            edit(button) {
                accessibilityId = FIRST_MESSAGE
                accessibilityLabel = "Jump to first message"
                absolute = true
                gravity = "top|start"
            }
            edit(IMAGE) { uri = iconUri("ic_mana_arrow_large_up") }
        }
        Views.on(view { accessibilityId(FIRST_MESSAGE) }, "press") { button, _ ->
            val channel = OpenChat.channelOf(button) ?: return@on false
            val first = Rest.get(ListMessages, channel, query = mapOf("after" to "0", "limit" to "1"))
                .handle { oldest, _ -> oldest?.body?.lastOrNull()?.id ?: channel }
            OpenChat.serverOf(channel).thenAcceptBoth(first) { server, message ->
                Host.send(Link(url = "https://discord.com/channels/$server/$channel/$message", isColdStart = false))
            }
            false
        }
    }
}
