// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import android.net.Uri
import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.discord.Message
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.MessageDelete
import app.reseam.discord.phoenix.gateway.MessageDeleteBulk
import app.reseam.discord.phoenix.gateway.MessageUpdate
import app.reseam.discord.phoenix.host.BackgroundUploads
import app.reseam.discord.phoenix.host.Host
import app.reseam.discord.phoenix.rest.CreateMessage
import app.reseam.discord.phoenix.rest.Rest
import java.util.TreeMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

private const val MAX_CHATS = 200
private const val MAX_MEDIA = 10_000

/** A message Phoenix was given, by what its row can show of it. */
internal class GivenMessage(message: Message) {
    val id = message.id.toLong()
    val channel = message.channelId
    val author = message.author.id

    // A link alone can be drawn as its card, any other text names its row.
    val silent = message.content.none(Char::isWhitespace) && (message.content.isEmpty() || message.content.startsWith("http"))

    // Images, videos and voice messages are drawn without their name.
    val files = message.attachments.filter { it.height == null && it.waveform == null }.map { listOfNotNull(it.title, it.filename) }
    val pictured = message.attachments.any { it.height != null }
    val voiced = message.attachments.any { it.waveform != null }

    // A forward or a link shows the attachments of another message.
    val media: Set<String> = buildSet {
        val forwarded = message.messageSnapshots.orEmpty().map { it.message }
        (message.attachments + forwarded.flatMap { it.attachments }).forEach { add(mediaKey(it.url)); add(mediaKey(it.proxyUrl)) }
        (message.embeds + forwarded.flatMap { it.embeds }).flatMap { listOfNotNull(it.image, it.thumbnail, it.video) }
            .forEach { shown -> listOfNotNull(shown.url, shown.proxyUrl).mapTo(this, ::mediaKey) }
    }

    var deleted = false

    /** The message proven to be drawn right after this one. */
    var next: Long? = null
}

/** The messages Phoenix was given and still draws, by chat, in the order it draws them. */
internal object GivenMessages {
    private val chats = lastUsed<String, TreeMap<Long, GivenMessage>>(MAX_CHATS)
    private val byMedia = lastUsed<String, Set<Long>>(MAX_MEDIA)

    // Phoenix keeps showing what it uploads from the picked file, here by the name Discord stored it under.
    private val uploads = ConcurrentHashMap<String, String>()
    private val following = AtomicBoolean()

    /** Changes whenever the messages do. */
    var version = 0
        private set

    fun follow() {
        if (!following.compareAndSet(false, true)) return
        Phoenix.ungated {
            Messages.onSaved(::add)
            Messages.edit(::add)
            Host.edit(BackgroundUploads.Start) { upload ->
                upload.file?.let { uploads[Uri.parse(upload.url).path!!.removePrefix("/")] = it }
            }
            Rest.onResponse(CreateMessage) { request, sent ->
                add(sent.body)
                request.body.attachments?.mapNotNull { it.uploadedFilename?.let(uploads::remove) }?.forEach { index(it, sent.body.id.toLong()) }
            }
            Gateway.edit(MessageDelete) { mark(listOf(it.id), deleted = true) }
            Gateway.edit(MessageDeleteBulk) { mark(it.ids, deleted = true) }
        }
    }

    /** Counts [ids] as drawn again, since Phoenix was never told of their deletion. */
    fun keep(ids: Collection<String>) = mark(ids, deleted = false)

    /** Runs [read] while no message comes in or goes. */
    fun <T> reading(read: () -> T): T = synchronized(this, read)

    operator fun get(id: Long): GivenMessage? = reading { chats.values.firstNotNullOfOrNull { it[id] } }

    fun chats(): List<List<GivenMessage>> = chats.values.map(::drawn)

    fun chat(channel: String): List<GivenMessage> = drawn(chats.getValue(channel))

    fun between(channel: String, after: Long, before: Long): List<GivenMessage> = drawn(chats.getValue(channel).subMap(after, false, before, false))

    /** The messages that show any of [media]. */
    fun showing(media: Collection<String>): Set<Long> = reading { media.flatMapTo(HashSet()) { byMedia[it].orEmpty() } }

    private fun drawn(messages: Map<Long, GivenMessage>) = messages.values.filterNot { it.deleted }

    private fun add(message: Message) {
        val given = GivenMessage(message)
        reading {
            val chat = if (message is MessageUpdate) chats[given.channel]?.takeIf { given.id in it } else chats.getOrPut(given.channel, ::TreeMap)
            chat?.put(given.id, given)?.let { given.next = it.next }
            given.media.forEach { index(it, given.id) }
            version++
        }
    }

    private fun mark(ids: Collection<String>, deleted: Boolean) = reading {
        ids.forEach { this[it.toLong()]?.deleted = deleted }
        version++
    }

    private fun index(media: String, message: Long) {
        reading { byMedia.merge(media, setOf(message)) { ids, more -> ids + more } }
    }
}

/** An attachment by its path, which is the same at whichever host or size Discord serves it, or a picked file by its uri. */
internal fun mediaKey(uri: String) = Uri.parse(uri).takeIf { it.scheme == "https" }?.path?.substringBeforeLast('.') ?: uri
