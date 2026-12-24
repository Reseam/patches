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
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.ViewProps.ForceValue
import app.reseam.discord.phoenix.ui.ViewProps.IntOrString
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.field
import app.reseam.discord.phoenix.ui.forceValue
import app.reseam.discord.phoenix.ui.on
import app.reseam.discord.phoenix.ui.value
import app.reseam.discord.phoenix.ui.view
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.Timer
import java.util.TimerTask
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.schedule

private const val HOLD_MS = 2000L
private val PRESS_EVENTS = listOf("pressIn", "pressOut")

// Holding send shows the draft as a message only this phone sees, the way Discord shows its own ephemeral replies.
// Android's long press comes after 400 ms, too soon for a slow press, so the hold is timed here.
internal object DraftPreview {
    private val send = view { accessibilityId("send") }
    private val drafts = ConcurrentHashMap<Int, Draft>()
    @Volatile private var me: User? = null
    private val timer = Timer(true)
    @Volatile private var hold: TimerTask? = null
    @Volatile private var previewed = false

    init {
        OpenChat.follow()
        Gateway.edit(Ready) { me = it.user }
        Views.edit(COMPOSER) { draftIn(this).given((value as? IntOrString.String)?.value, forceValue) }
        Views.on(COMPOSER, "changeText") { composer, change ->
            draftIn(composer).text = change.field("text")!!.string()
            true
        }
        Views.edit(send) { on = on.orEmpty() + (PRESS_EVENTS - on.orEmpty().toSet()) }
        Views.on(send, "pressIn") { button, _ ->
            previewed = false
            hold = timer.schedule(HOLD_MS) { previewed = preview(button) }
            false
        }
        Views.on(send, "pressOut") { _, _ ->
            hold?.cancel()
            false
        }
        // Sending puts another button in this one's place, which then never hears that the press ended.
        Views.on(send, "press") { _, _ ->
            hold?.cancel()
            !previewed
        }
    }

    // Whether there was a draft to show. Without one the press sends as usual.
    private fun preview(button: View): Boolean {
        if (Views.all(send).none { it.id == button.id }) return false
        val draft = button.ancestors.firstNotNullOfOrNull { it.find(COMPOSER) }?.let { draftIn(it).text }
        val channel = OpenChat.channelOf(button)
        if (draft.isNullOrBlank() || channel == null) return false
        return show(channel, draft)
    }

    private fun draftIn(composer: View) = drafts.getOrPut(composer.id, ::Draft)

    private fun show(channel: String, draft: String): Boolean {
        val author = me ?: return false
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
        return true
    }
}

// The text in a composer: what the user typed last, or what Phoenix put there since, such as a saved draft.
private class Draft {
    @Volatile var text = ""
    private var value: String? = null
    private var forced: Long? = null

    fun given(value: String?, force: ForceValue?) {
        if (force != null && force.seq != forced) text = force.text.orEmpty()
        else if (value != this.value) text = value.orEmpty()
        this.value = value
        forced = force?.seq
    }
}

private fun isoTime(time: Long): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(time))
