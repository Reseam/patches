// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SaveToDeviceMenu")

package app.reseam.youtube.downloads

import android.util.SparseArray
import android.view.Menu
import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Menus
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.string
import app.reseam.youtube.navigation.Commands
import app.reseam.youtube.savetodevice.OFFLINE_ENDPOINT_ID
import app.reseam.youtube.savetodevice.OFFLINE_PLAYLIST_ENDPOINT
import app.reseam.youtube.savetodevice.OFFLINE_VIDEO_ENDPOINT
import app.reseam.youtube.savetodevice.SaveMenuItem
import app.reseam.youtube.savetodevice.isPlaylistSaved
import app.reseam.youtube.savetodevice.newSaveMenuItem
import app.reseam.youtube.savetodevice.onMenuItemClick
import app.reseam.youtube.savetodevice.onPlaylistDownloadRequested
import app.reseam.youtube.savetodevice.onVideoDownloadRequested
import app.reseam.youtube.savetodevice.register
import app.reseam.youtube.savetodevice.removePlaylistsWith
import app.reseam.youtube.savetodevice.removeVideosWith
import app.reseam.youtube.savetodevice.saveMenuItem
import app.reseam.youtube.savetodevice.savePlaylist
import app.reseam.youtube.settings.DownloadSettings
import app.reseam.youtubesavetodevice.settings.YouTubeSaveToDeviceStrings

// An icon YouTube draws in menus: a phone with a download arrow.
internal const val ICON_OUTLINE_MOBILE_DOWNLOAD = 760L

private const val ENDPOINT_ACTION = 2
private const val ENDPOINT_OFFLINEABILITY = 4
private const val ENDPOINT_CHOICE = 6
private const val ACTION_ADD = 1L
private const val ACTION_REMOVE = 2L

@Volatile private var videoController: Any? = null
@Volatile private var playlistController: Any? = null

// The playlist of the page whose options menu is being filled, which happens on the main thread.
private var pagePlaylistId: String? = null

// R8 renames the menu item message and the controllers, so the Save to device patch emits these bodies.
@Export external fun itemBytes(item: Any): ByteArray

@Export external fun parseItem(bytes: ByteArray): Any

@Export external fun removeVideo(controller: Any, videoId: String)

@Export external fun removePlaylist(controller: Any, playlistId: String)

@Export
fun followDownloadItems() {
    Menus.saveFollowsDownload = true
}

@Export
fun setVideoController(controller: Any) {
    videoController = controller
}

@Export
fun setPlaylistController(controller: Any) {
    playlistController = controller
}

/** The app makes its controllers when they are first needed; before that its own command removes a download. */
@Export
fun onCommandsReady() {
    removeVideosWith { videoId ->
        videoController?.let { removeVideo(it, videoId) } ?: Commands.route(removal(OFFLINE_VIDEO_ENDPOINT, videoId))
    }
    removePlaylistsWith { playlistId ->
        playlistController?.let { removePlaylist(it, playlistId) } ?: Commands.route(removal(OFFLINE_PLAYLIST_ENDPOINT, playlistId))
    }
}

private fun removal(endpoint: Int, id: String): Proto.Writer =
    Proto.Writer().message(endpoint, Proto.Writer().string(OFFLINE_ENDPOINT_ID, id).number(ENDPOINT_ACTION, ACTION_REMOVE))

@Export
fun onVideoDownload(command: ByteArray) {
    requestedVideo(command)?.let(::onVideoDownloadRequested)
}

/** A playlist's offline endpoint comes again, with the choice, once a quality is chosen. */
@Export
fun onPlaylistDownload(endpoint: ByteArray) {
    val fields = Proto.fields(endpoint)
    if (fields.bytes(ENDPOINT_CHOICE) == null) fields.string(OFFLINE_ENDPOINT_ID)?.let(::onPlaylistDownloadRequested)
}

/** Save to device for the downloaded video a menu's Delete from downloads is for, or null when it is not complete. */
@Export
fun saveItem(deleteItem: Any): Any? =
    saveMenuItem(YouTubeContext.applicationContext, itemBytes(deleteItem), ICON_OUTLINE_MOBILE_DOWNLOAD)?.let(::message)

/** Save to device for the video a menu's Download is for. */
@Export
fun newSaveItem(downloadItem: Any): Any? = newSaveMenuItem(itemBytes(downloadItem), ICON_OUTLINE_MOBILE_DOWNLOAD)?.let(::message)

private fun message(item: SaveMenuItem): Any = parseItem(item.bytes).also { register(it, item) }

/** Runs after a menu closed for a tapped item. */
@Export
fun onClick(item: Any?) = onMenuItemClick(item, YouTubeContext.mainActivity) { Commands.route(it) }

@Export
fun onPageMenu() {
    pagePlaylistId = null
}

/** Shuffle in a playlist page's menu plays that playlist. */
@Export
fun onPageMenuItem(command: ByteArray) {
    Proto.bytes(command, Endpoints.WATCH)?.let { Proto.string(it, Endpoints.WATCH_PLAYLIST_ID) }?.let { pagePlaylistId = it }
}

/** Adds Save to device to a playlist page's menu, below the [items] the app put there. */
@Export
fun addToPageMenu(menu: Menu, items: SparseArray<*>) {
    val playlistId = pagePlaylistId ?: return
    if (!DownloadSettings.unlockDownloads.value && !isPlaylistSaved(YouTubeContext.applicationContext, playlistId)) return
    menu.add(Menu.NONE, Menu.NONE, items.size(), YouTubeSaveToDeviceStrings.saveToDevice).setOnMenuItemClickListener {
        YouTubeContext.mainActivity?.let { activity ->
            savePlaylist(activity, playlistId) { Commands.route(downloadPlaylist(playlistId)) }
        }
        true
    }
}

private fun downloadPlaylist(playlistId: String): Proto.Writer {
    val endpoint =
        Proto.Writer()
            .string(OFFLINE_ENDPOINT_ID, playlistId)
            .number(ENDPOINT_ACTION, ACTION_ADD)
            .bytes(ENDPOINT_OFFLINEABILITY, unlockedOfflineability())
    return Proto.Writer().message(OFFLINE_PLAYLIST_ENDPOINT, endpoint)
}
