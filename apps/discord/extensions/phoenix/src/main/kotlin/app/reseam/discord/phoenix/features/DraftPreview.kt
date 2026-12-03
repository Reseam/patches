// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.discord.Message
import app.reseam.discord.phoenix.discord.MessageFlags
import app.reseam.discord.phoenix.discord.MessageType
import app.reseam.discord.phoenix.discord.PartialUser
import app.reseam.discord.phoenix.discord.User
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.MessageCreate
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.discord.phoenix.snowflake
import app.reseam.discord.phoenix.string
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.field
import app.reseam.discord.phoenix.ui.on
import app.reseam.discord.phoenix.ui.view
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// A long press on send shows the draft as a message only this phone sees, the way Discord shows its own ephemeral replies.
internal object DraftPreview {
    private val send = view { accessibilityId("send") }
    @Volatile private var draft = ""
    @Volatile private var me: User? = null

    init {
        OpenChannel.follow()
        Gateway.edit(Ready) { me = it.user }
        Views.on(COMPOSER, "changeText") { _, change ->
            draft = change.field("text")!!.string()
            true
        }
        Views.edit(send) { if ("longPress" !in on.orEmpty()) on = on.orEmpty() + "longPress" }
        Views.on(send, "longPress") { _, _ ->
            preview()
            false
        }
    }

    private fun preview() {
        val channel = OpenChannel.id ?: return
        val author = me ?: return
        if (draft.isBlank()) return
        val now = System.currentTimeMillis()
        val message = Message().apply {
            id = snowflake(now)
            channelId = channel
            this.author = PartialUser(author.json)
            content = draft
            timestamp = isoTime(now)
            editedTimestamp = null
            tts = false
            mentionEveryone = false
            mentions = mutableListOf()
            mentionRoles = mutableListOf()
            attachments = mutableListOf()
            embeds = mutableListOf()
            components = mutableListOf()
            pinned = false
            type = MessageType.DEFAULT
            flags = MessageFlags.EPHEMERAL
        }
        Gateway.dispatch(MessageCreate, MessageCreate(message.json))
    }
}

private fun isoTime(time: Long): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(time))
