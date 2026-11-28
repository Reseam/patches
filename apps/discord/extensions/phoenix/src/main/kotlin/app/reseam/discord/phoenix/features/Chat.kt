// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Chat")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.WireValue
import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.discord.AllowedMentions
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.MessageDelete
import app.reseam.discord.phoenix.gateway.MessageDeleteBulk
import app.reseam.discord.phoenix.rest.CreateMessage
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.snowflakeTime
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.background
import app.reseam.discord.phoenix.ui.field
import app.reseam.discord.phoenix.ui.text
import app.reseam.discord.phoenix.ui.view
import app.reseam.discord.phoenix.ui.with
import app.reseam.discord.phoenix.wire
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

private const val DELETED_BACKGROUND = 0x33F23F43L

// An h:mm clock that has no seconds yet.
private val CLOCK = Regex("(?<![:\\d])(\\d{1,2}:\\d{2})(?![:\\d])")

@Export
fun addSourceCards(gate: Gate) = gate { SourceCards }

@Export
fun cleanOutgoingLinks(gate: Gate) = gate {
    Rest.edit(CreateMessage) { it.body.content = it.body.content?.let(::cleanLinks) }
}

@Export
fun coloredNames(gate: Gate) = gate { ColoredNames }

@Export
fun deleteWithoutConfirmation(gate: Gate) = gate {
    Views.on(view { accessibilityId(MessageAction.id("delete")) }, "press") { _, _ ->
        MessageActions.confirmNext()
        true
    }
}

// A message row's swipe to reply or edit is its pan worklet.
@Export
fun disableMessageSwipes(gate: Gate) = gate {
    Views.edit(MESSAGE_ROW) { set("panWorklet", WireValue.Null) }
}

@Export
fun draftPreview(gate: Gate) = gate { DraftPreview }

@Export
fun hideBlockedMessages(gate: Gate) {
    BlockedUsers.follow()
    gate { Messages.hide { it.author.id in BlockedUsers } }
}

// A jump Phoenix animates through the message list is asked again without the animation.
@Export
fun instantChatJumps(gate: Gate) = gate {
    Views.editScroll(MESSAGE_LIST) { _, request ->
        request.takeIf { it.field("animated") == wire(true) }?.with("animated", wire(false))
    }
}

@Export
fun jumpToFirstMessage(gate: Gate) = gate { JumpToFirstMessage }

@Export
fun keepDeletedMessages(gate: Gate) = gate {
    val deleted = ConcurrentHashMap.newKeySet<String>()
    fun keep(ids: Collection<String>): Boolean {
        deleted += ids
        Views.refresh()
        return false
    }
    Gateway.on(MessageDelete) { keep(listOf(it.id)) }
    Gateway.on(MessageDeleteBulk) { keep(it.ids) }
    Views.edit(MessageContent) { message -> if (message in deleted) background = DELETED_BACKGROUND }
}

@Export
fun localEditHistory(gate: Gate) = gate { EditHistory }

@Export
fun moderatorBadges(gate: Gate) = gate { ModeratorBadges }

@Export
fun preciseTimestamps(gate: Gate) = gate {
    Views.edit(MessageTimestamp) { message ->
        text = text?.let { CLOCK.replaceFirst(it, "$1:%02d".format(snowflakeTime(message) / 1000 % 60)) }
    }
}

@Export
fun quickReplyAndDelete(gate: Gate) {
    val own = OwnMessages()
    gate { QuickActions(own) }
}

@Export
fun repliesWithoutPings(gate: Gate) = gate {
    Rest.edit(CreateMessage) { send ->
        val message = send.body
        if (message.messageReference == null) return@edit
        // Without allowed mentions Discord parses every kind.
        val mentions = message.allowedMentions ?: AllowedMentions().apply { parse = mutableListOf("users", "roles", "everyone") }
        message.allowedMentions = mentions.apply { repliedUser = false }
    }
}

// Discord's own Reveal spoilers, the action its screen reader offers on a message with spoilers.
@Export
fun revealSpoilers(gate: Gate) = gate {
    val revealed = ConcurrentHashMap.newKeySet<Int>()
    Views.edit(view { matching(TEXT); on("accessibilityTap"); within(MESSAGE_ROW) }) {
        if (revealed.add(id)) Views.send(this, "accessibilityTap")
    }
}

// A blocked group is collapsed to a row holding one pressable label until Discord's own press opens it.
@Export
fun showBlockedMessages(gate: Gate) = gate {
    BlockedUsers.follow()
    val opened = ConcurrentHashMap.newKeySet<Int>()
    val collapsed = view {
        on("press")
        childCount(1)
        child(TEXT)
        only()
        lacks(MESSAGE_ROW)
        within(MESSAGE_LIST)
    }
    Views.edit(collapsed) { if (BlockedUsers.any && opened.add(id)) Views.send(this, "press") }
}

// Discord's own Leaving Discord warning, answered with its first, primary button.
@Export
fun skipMaskedLinkWarnings(gate: Gate) = gate {
    val answered = ConcurrentHashMap.newKeySet<Int>()
    Views.edit(view { matching(AlertAction.match); within(view { contains(view { accessibilityId("masked-link-url") }) }) }) {
        if (previous == null && answered.add(id)) Views.send(this, "press")
    }
}
