// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.WireValue
import app.reseam.discord.phoenix.opaque
import app.reseam.discord.phoenix.ui.Copy
import app.reseam.discord.phoenix.ui.KeyedIds
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.ViewMatch
import app.reseam.discord.phoenix.ui.ViewProps
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.background
import app.reseam.discord.phoenix.ui.color
import app.reseam.discord.phoenix.ui.copy
import app.reseam.discord.phoenix.ui.fontWeight
import app.reseam.discord.phoenix.ui.hidden
import app.reseam.discord.phoenix.ui.margin
import app.reseam.discord.phoenix.ui.opacity
import app.reseam.discord.phoenix.ui.padding
import app.reseam.discord.phoenix.ui.radius
import app.reseam.discord.phoenix.ui.text
import app.reseam.discord.phoenix.ui.uri
import app.reseam.discord.phoenix.ui.view
import java.util.concurrent.ConcurrentHashMap

// Discord's components, keyed by what they show.
internal val MessageContent = KeyedIds("message.content:")
internal val MessageAuthor = KeyedIds("message.author:")
internal val MessageTimestamp = KeyedIds("message.timestamp:")
internal val MessageAvatar = KeyedIds("message.avatar:")
internal val MessageAction = KeyedIds("message.actions.")
internal val AlertAction = KeyedIds("alert-action:")
internal val ServerItem = KeyedIds("navigation.server:")
internal val ChannelItem = KeyedIds("navigation.channel:")
internal val VoiceUser = KeyedIds("voice-user-")
internal val AppIconRow = KeyedIds("app-icon-")
internal val CustomEmoji = KeyedIds("expression.emoji:custom:")
internal val Sticker = KeyedIds("expression.sticker:")
internal val SearchResult = KeyedIds("search.result:")

internal val TEXT = view { kind("text") }
internal val IMAGE = view { kind("image") }
internal val VIDEO = view { kind("video") }
internal const val MESSAGE_ROW_ID = "message-row"
internal val MESSAGE_ROW = view { accessibilityId(MESSAGE_ROW_ID) }
internal val MESSAGE_LIST = view { kind("list"); contains(MESSAGE_ROW) }
internal val COMPOSER = view { accessibilityId("composer") }

internal val MessageText = MessageContent.part(TEXT)

// The first action of an alert is its primary one.
internal val ALERT = view { kind("modal"); contains(AlertAction.match) }

internal val CONFIRMATION = view { matching(ALERT); contains(view { accessibilityId("alert-message-preview") }) }

// Presses the primary action of the alerts [match] finds and [take] wants, once [ready] matches inside them.
// Every view of an accepted alert is concealed, since they draw apart from the modal; while waiting for
// [ready] they only turn transparent, since a hidden container never lays out its children.
internal fun acceptAlerts(match: ViewMatch, ready: ViewMatch? = null, take: () -> Boolean = { true }) {
    val accepted = ConcurrentHashMap.newKeySet<Int>()
    val pressed = ConcurrentHashMap.newKeySet<Int>()
    fun View.accept() {
        if (pressed.add(id)) Views.emit(find(AlertAction.match)!!, "press")
    }
    fun View.conceal() {
        if (ready == null) hidden = true else opacity = 0f
    }
    Views.edit(match) {
        if (id !in accepted) {
            if (!take()) return@edit
            accepted += id
            if (ready == null) accept()
        }
        conceal()
    }
    Views.edit(view { within(match) }) { if (ancestors.any { it.id in accepted }) conceal() }
    if (ready != null) Views.edit(view { matching(ready); within(match) }) { ancestors.firstOrNull { it.id in accepted }?.accept() }
}

private val SEARCH_RESULT_HEADER = view { precedes(view { accessibilityId("message-row-chat-item") }) }
internal val SearchResultTime = SearchResult.part(view { matching(TEXT); follows(view { child(TEXT) }); within(SEARCH_RESULT_HEADER) })

// The row of a message's names, Discord's badges such as APP after them, beside the message's timestamp.
internal val MessageHeader = MessageAuthor.holder()
internal val VoiceUserName = VoiceUser.firstPart(TEXT)

internal fun iconUri(name: String) = "res://$name"

internal fun textSpan(text: String, color: Long?) = ViewProps.Span().also { span ->
    span.text = text
    span.color = color?.toDouble()
}

internal fun mutedColor(text: View) = Views.all(MessageTimestamp.match).firstOrNull()?.color ?: text.color

internal fun icon(name: String) = view { has(View::uri, iconUri(name)) }

// The menu a long press on a server in the rail opens.
internal val RAIL = view { kind("list"); contains(ServerItem.match) }
internal val RAIL_MENU = view { kind("popover"); contains(icon("ic_mana_envelope")); contains(view { accessibilityIdStartingWith("menu-row") }) }
internal val RAIL_MARK_AS_READ = view { matching(ROW); child(icon("ic_mana_envelope")); within(RAIL_MENU) }
internal val RAIL_MORE_OPTIONS = view { matching(ROW); child(icon("ic_mana_settings")); within(RAIL_MENU) }

private val BADGE_PADDING = WireValue.Rect(4f, 0f, 4f, 0f)
private val NO_MARGIN = WireValue.Rect(0f, 0f, 0f, 0f)
private val WHITE = opaque(0xFFFFFF)

// A badge after a message header's names in the style of Discord's own, such as APP, made from the
// timestamp's text without the margin that sets it on the names' baseline.
internal fun View.badge(label: String, color: Int): Copy? {
    val time = parent?.find(MessageTimestamp.match) ?: return null
    return copy(time) {
        edit(time) {
            accessibilityLabel = label
            text = label
            this.color = WHITE
            background = opaque(color)
            radius = 4f
            padding = BADGE_PADDING
            margin = NO_MARGIN
            fontWeight = 600
        }
    }
}
