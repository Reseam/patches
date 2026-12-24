// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Chat")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.WireValue
import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.bridge.application
import app.reseam.discord.phoenix.rest.CreateMessage
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.snowflakeTime
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityChecked
import app.reseam.discord.phoenix.ui.accessibilityTapLabel
import app.reseam.discord.phoenix.ui.field
import app.reseam.discord.phoenix.ui.on
import app.reseam.discord.phoenix.ui.spans
import app.reseam.discord.phoenix.ui.text
import app.reseam.discord.phoenix.ui.view
import app.reseam.discord.phoenix.ui.with
import app.reseam.discord.phoenix.wire
import app.reseam.discord.translate.MessageTranslations
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

// An h:mm clock that has no seconds yet.
private val CLOCK = Regex("(?<![:\\d])(\\d{1,2}:\\d{2})(?![:\\d])")

@Export
fun addSourceCards(gate: Gate) = gate { SourceCards }

@Export
fun badgeVault(gate: Gate) = gate { VaultBadges }

@Export
fun cleanOutgoingLinks(gate: Gate) = gate {
    Rest.edit(CreateMessage) { it.body.content = it.body.content?.let(::cleanLinks) }
}

@Export
fun coloredNames(gate: Gate) = gate { ColoredNames }

@Export
fun copyProfileText(gate: Gate) = gate { ProfileText }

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
fun keepDeletedMessages(gate: Gate) = gate { DeletedMessages(archive) }

@Export
fun localEditHistory(gate: Gate) = gate { EditHistory(archive) }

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

private val REPLY_PING = view { accessibilityId("composer.reply_mention") }

// Turns the reply bar's own switch off whenever Discord turned it on, also for a reply that takes over an open bar.
@Export
fun repliesWithoutPings(gate: Gate) = gate {
    val wanted = ConcurrentHashMap.newKeySet<Int>()
    val turningOff = ConcurrentHashMap.newKeySet<Int>()
    Views.on(REPLY_PING, "press") { switch, _ ->
        if (switch.accessibilityChecked == true) wanted -= switch.id else wanted += switch.id
        true
    }
    Views.edit(REPLY_PING) {
        if (accessibilityChecked != true) turningOff -= id
        else if (id !in wanted && turningOff.add(id)) Views.send(this, "press")
    }
}

// Discord's own Reveal spoilers, the action its screen reader offers on text with spoilers. On other text the same
// tap opens its link, such as the Dismiss of a message only the user can see, and is named by the link's words.
@Export
fun revealSpoilers(gate: Gate) = gate {
    val revealing = ConcurrentHashMap.newKeySet<Int>()
    Views.edit(view { matching(TEXT); within(MESSAGE_ROW) }) {
        val action = accessibilityTapLabel?.takeIf { "accessibilityTap" in on.orEmpty() }
        val shown = spans?.joinToString("") { it.text.orEmpty() } ?: text.orEmpty()
        if (action == null || action in shown) revealing -= id
        else if (revealing.add(id)) Views.send(this, "accessibilityTap")
    }
}

@Export
fun reviewDb(gate: Gate) = gate { Reviews() }

// A blocked group is collapsed to a row holding one pressable label until Discord's own press opens it. It is a row
// of the message list itself, unlike a button inside a message.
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
    Views.edit(collapsed) { if (parent?.parent?.kind == "list" && BlockedUsers.any && opened.add(id)) Views.send(this, "press") }
}

// Discord's own Leaving Discord warning, answered with its primary button.
@Export
fun skipMaskedLinkWarnings(gate: Gate) = gate {
    acceptAlerts(view { matching(ALERT); contains(view { accessibilityId("masked-link-url") }) })
}

@Export
fun translateMessages(gate: Gate) = gate { Translations(MessageTranslations.of(application)) }
