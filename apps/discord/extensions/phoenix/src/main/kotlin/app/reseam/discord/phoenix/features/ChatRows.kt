// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import android.net.Uri
import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.discord.Message
import app.reseam.discord.phoenix.host.BackgroundUploads
import app.reseam.discord.phoenix.host.Host
import app.reseam.discord.phoenix.rest.CreateMessage
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.src
import app.reseam.discord.phoenix.ui.uri
import java.util.concurrent.ConcurrentHashMap

private const val MAX_MEDIA = 1000

private val MESSAGE_IDS = listOf(MessageTimestamp, MessageAuthor, MessageAvatar, MessageContent)

// The message a chat row shows, by its header's ids first, since a reply's preview of another message is
// text too. A row continuing its author's group with media alone has none, so it is known by its media.
internal object ChatRows {
    private val byMedia = object : LinkedHashMap<String, Set<String>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Set<String>>) = size > MAX_MEDIA
    }

    // What this client uploads it keeps showing from the picked file, by the name Discord stored it under.
    private val uploads = ConcurrentHashMap<String, String>()

    init {
        Phoenix.ungated {
            Messages.edit { message -> mediaKeys(message).forEach { index(it, message.id) } }
            Host.on(BackgroundUploads.Start) { upload ->
                upload.file?.let { uploads[Uri.parse(upload.url).path!!.removePrefix("/")] = it }
                true
            }
            Rest.onResponse(CreateMessage) { request, sent ->
                request.body.attachments?.mapNotNull { it.uploadedFilename?.let(uploads::remove) }?.forEach { index(it, sent.body.id) }
            }
        }
    }

    fun messageOf(row: View): String? =
        MESSAGE_IDS.firstNotNullOfOrNull { ids -> row.find(ids.match)?.let(ids::keyOf) }
            ?: row.findAll(VIDEO).plus(row.findAll(IMAGE)).firstNotNullOfOrNull { media -> (media.src ?: media.uri)?.let { uri -> synchronized(byMedia) { byMedia[key(uri)] }?.singleOrNull() } }

    private fun index(media: String, message: String) {
        synchronized(byMedia) { byMedia.merge(key(media), setOf(message)) { ids, more -> ids + more } }
    }

    // A served media's path names it whichever host or size Discord serves it at; a local one is its own uri.
    private fun key(uri: String) = Uri.parse(uri).takeIf { it.scheme == "https" }?.path?.substringBeforeLast('.') ?: uri

    private fun mediaKeys(message: Message) = buildList {
        message.attachments.forEach { add(it.url); add(it.proxyUrl) }
        message.embeds.flatMap { listOfNotNull(it.image, it.thumbnail, it.video) }.forEach { add(it.url); it.proxyUrl?.let(::add) }
        message.stickerItems?.forEach { add("/stickers/${it.id}") }
    }
}
