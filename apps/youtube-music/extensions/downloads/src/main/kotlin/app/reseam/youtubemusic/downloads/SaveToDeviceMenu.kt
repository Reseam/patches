// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SaveToDeviceMenu")

package app.reseam.youtubemusic.downloads

import android.content.Context
import android.view.View
import app.reseam.bundle.findActivity
import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.contains
import app.reseam.youtube.savetodevice.OFFLINE_PLAYLIST_ENDPOINT
import app.reseam.youtube.savetodevice.OFFLINE_VIDEO_ENDPOINT
import app.reseam.youtube.savetodevice.onMenuItemClick
import app.reseam.youtube.savetodevice.onPlaylistDownloadRequested
import app.reseam.youtube.savetodevice.onVideoDownloadRequested
import app.reseam.youtube.savetodevice.playlistSave
import app.reseam.youtube.savetodevice.register
import app.reseam.youtube.savetodevice.removePlaylistsWith
import app.reseam.youtube.savetodevice.removeVideosWith
import app.reseam.youtube.savetodevice.saveMenuItem
import app.reseam.youtube.savetodevice.videoSave
import app.reseam.youtubemusic.settings.YouTubeMusicSettings

// An icon YouTube Music draws in menus: a phone with an arrow into it.
private const val ICON_OPEN_IN_PHONE = 987L

private val DOWNLOAD_MARKS = listOf(PREMIUM_SHEET, fieldTag(OFFLINE_UPSELL_ENDPOINT))
private val DOWNLOADED_MARKS = listOf(fieldTag(OFFLINE_VIDEO_ENDPOINT), fieldTag(OFFLINE_PLAYLIST_ENDPOINT))

// R8 renames the menu item and command messages and the controllers, so the Save to device patch emits these bodies.
@Export external fun itemBytes(item: Any): ByteArray

@Export external fun parseItem(bytes: ByteArray): Any

@Export external fun runCommand(router: Any, command: ByteArray)

@Export external fun removeTrack(controller: Any, videoId: String)

@Export external fun removePlaylist(controller: Any, playlistId: String)

@Export
fun setTrackController(controller: Any) {
    removeVideosWith { removeTrack(controller, it) }
}

@Export
fun setPlaylistController(controller: Any) {
    removePlaylistsWith { removePlaylist(controller, it) }
}

/** Runs as the app starts the download an offline upsell's [params] name. */
@Export
fun onDownload(params: String) {
    videoId(params)?.let(::onVideoDownloadRequested)
    playlistId(params)?.let(::onPlaylistDownloadRequested)
}

@Export
fun addItems(context: Context, menu: ByteArray, items: MutableList<Any?>?) {
    if (items == null) return
    addNewSave(context, menu, items)
    for (index in items.indices.reversed()) {
        val item = items[index] ?: continue
        val save = saveMenuItem(context, itemBytes(item), ICON_OPEN_IN_PHONE) ?: continue
        val message = parseItem(save.bytes)
        register(message, save)
        items.add(index + 1, message)
    }
}

// Below the Download of a song, playlist or album that is not downloaded, which is the one that carries an upsell. A
// playlist's or album's page has its Download outside the menu, which gets the item below Add to queue.
private fun addNewSave(context: Context, menu: ByteArray, items: MutableList<Any?>) {
    val target = queueTarget(menu) ?: return
    val bytes = items.map { it?.let(::itemBytes) ?: ByteArray(0) }
    if (bytes.any { item -> DOWNLOADED_MARKS.any(item::contains) }) return
    val download = bytes.indexOfFirst { item -> DOWNLOAD_MARKS.any(item::contains) }
    val videoId = Proto.string(target, TARGET_VIDEO_ID)
    val playlistId = Proto.string(target, TARGET_PLAYLIST_ID)
    val save =
        when {
            videoId != null && download >= 0 -> videoSave(videoId, offlineUpsell(videoId), ICON_OPEN_IN_PHONE)
            playlistId != null -> playlistSave(playlistId, playlistOfflineUpsell(playlistId), ICON_OPEN_IN_PHONE)
            else -> return
        }
    if (!YouTubeMusicSettings.unlockDownloads.value && !save.isDownloaded(context)) return
    val message = parseItem(save.bytes)
    register(message, save)
    items.add((if (download >= 0) download else bytes.indexOfLast { it.contains(QUEUE_ADD_TAG) }) + 1, message)
}

@Export
fun onClick(item: Any?, view: View?, router: Any) =
    onMenuItemClick(item, view?.context?.findActivity()) { runCommand(router, it) }
