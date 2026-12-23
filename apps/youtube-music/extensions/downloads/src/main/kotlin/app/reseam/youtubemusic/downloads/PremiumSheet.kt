// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PremiumSheet")

package app.reseam.youtubemusic.downloads

import android.view.View
import app.reseam.bundle.identifier
import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.contains
import app.reseam.youtubemusic.queue.MenuTarget
import java.lang.ref.WeakReference

private const val ENDPOINT_TAG = "com.google.android.libraries.youtube.innertube.endpoint.tag"
private const val SENDER_VIEW = "com.google.android.libraries.youtube.rendering.elements.sender_view"

// Some accounts' Download opens a Premium sheet that names no song.
internal val PREMIUM_SHEET = "premium_upsell".toByteArray()

// A command that opens a menu, and one that wraps an element's command: a sheet to show, or a list the app runs
// one by one.
private const val MENU_COMMAND = 98150882
private const val ELEMENT_COMMAND = 204158123
private const val SHOW_SHEET = 278463287

internal val QUEUE_ADD_TAG = fieldTag(MenuTarget.ENDPOINT)

// A playlist's or album's ID behind its length byte. A page also names its mix, RDAMPL and the ID, which is another list.
private val PLAYLIST_ID = Regex("[\\x0b-\\x40](?=((?:PL|OLAK5uy_|RDCLAK5uy_)[\\w-]+))")

@Volatile private var playingVideoId: String? = null
@Volatile private var menuDownload: ByteArray? = null

// Taps are only handled on the main thread.
private var listSender = WeakReference<View>(null)
private var listDownload: ByteArray? = null

// R8 renames the element a tap comes from, so the Unlock downloads patch emits this body.
@Export external fun elementBytes(tag: Any): ByteArray?

@Export
fun onVideoChanged(videoId: String?) {
    playingVideoId = videoId
}

@Export
fun onMenuOpened(menu: ByteArray) {
    menuDownload = MenuTarget.of(menu)?.let { target ->
        target.videoId?.let(::offlineUpsell)
            ?: target.playlistId?.let(::playlistOfflineUpsell)
    }
}

/** The download to run in place of a tapped [command] that opens the Premium sheet, null for any other command. */
@Export
fun downloadInstead(command: ByteArray, context: Map<*, *>?): ByteArray? {
    if (!command.contains(PREMIUM_SHEET)) return null
    val sender = context?.get(SENDER_VIEW) as? View ?: return null
    val download = download(sender, context[ENDPOINT_TAG])
    if (holdsOtherCommands(command)) {
        // A list's commands come back here from the same view, without its element.
        listSender = WeakReference(sender)
        listDownload = download
        return null
    }
    return download ?: listDownload.takeIf { listSender.get() === sender }
}

private fun download(sender: View, tag: Any?): ByteArray? =
    when {
        sender.isInside("bottom_sheet_list") -> menuDownload
        sender.isInside("video_action_bar") -> playingVideoId?.let(::offlineUpsell)
        else -> tag?.let(::elementBytes)?.let(::playlistId)?.let(::playlistOfflineUpsell)
    }

// A menu and a list can hold the Download that opens the sheet without being it.
private fun holdsOtherCommands(command: ByteArray): Boolean {
    val fields = Proto.fields(command)
    if (fields.any { it.number == MENU_COMMAND } || command.contains(QUEUE_ADD_TAG)) return true
    val elementCommand = fields.bytes(ELEMENT_COMMAND) ?: return false
    return Proto.fields(elementCommand).none { it.number == SHOW_SHEET }
}

private fun playlistId(element: ByteArray): String? =
    PLAYLIST_ID.findAll(String(element, Charsets.ISO_8859_1)).firstNotNullOfOrNull { match ->
        val length = match.value[0].code
        match.groupValues[1].takeIf { it.length >= length }?.take(length)
    }

private fun View.isInside(id: String): Boolean {
    val parentId = context.identifier(id, "id")
    return generateSequence(this) { it.parent as? View }.any { it.id == parentId }
}

internal fun fieldTag(number: Int): ByteArray = Proto.Writer().bytes(number, ByteArray(0)).toByteArray().dropLast(1).toByteArray()
