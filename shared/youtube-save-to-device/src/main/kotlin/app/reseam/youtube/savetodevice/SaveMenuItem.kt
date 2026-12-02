// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import android.app.Activity
import android.content.Context
import android.util.Base64
import app.reseam.youtube.core.Proto
import app.reseam.youtubesavetodevice.settings.SaveToDeviceStrings
import java.util.WeakHashMap

// A menu item's service renderer: text, icon, the command a tap runs, and whether it is greyed out.
private const val SERVICE_ITEM = 66441155
private const val ITEM_TEXT = 1
private const val ITEM_ICON = 2
private const val ITEM_COMMAND = 3
private const val ITEM_DISABLED = 16
private const val TEXT_RUNS = 1
private const val RUN_TEXT = 1
private const val ICON_TYPE = 1

// The download item's command for a video and for a playlist. It names the video or playlist by its ID or, in
// older releases' Downloads list, by its entity key: a base64 message whose field 2 is the ID.
const val OFFLINE_VIDEO_ENDPOINT = 73080600
const val OFFLINE_PLAYLIST_ENDPOINT = 73082583
const val OFFLINE_ENDPOINT_ID = 1
private const val ENDPOINT_ENTITY_KEY = 7
private const val ENTITY_KEY_ID = 2

/** A Save to device item. [download] is the command that starts the app's download, for an item that can be new. */
class SaveMenuItem internal constructor(val bytes: ByteArray, internal val target: SaveTarget, internal val download: ByteArray? = null) {
    fun isDownloaded(context: Context): Boolean = OfflineStore(context).isSaved(target)
}

private val items = WeakHashMap<Any, SaveMenuItem>()

/**
 * Save to device for the download [downloadItem] is about, shaped like it with [iconType], or null when that
 * video or playlist is not fully downloaded.
 */
fun saveMenuItem(context: Context, downloadItem: ByteArray, iconType: Long): SaveMenuItem? =
    saveItemLike(downloadItem, iconType)?.takeIf { it.isDownloaded(context) }

/** Save to device for what [downloadItem] downloads, which its command downloads first. */
fun newSaveMenuItem(downloadItem: ByteArray, iconType: Long): SaveMenuItem? =
    saveItemLike(downloadItem, iconType)?.let { SaveMenuItem(it.bytes, it.target, command(downloadItem)) }

/** Save to device for a video, which [download] downloads first unless it is downloaded. */
fun videoSave(videoId: String, download: ByteArray, iconType: Long) =
    SaveMenuItem(serviceItem(iconType), SaveTarget.Video(videoId), download)

/** Save to device for a playlist or album, which [download] downloads first unless it is downloaded. */
fun playlistSave(playlistId: String, download: ByteArray, iconType: Long) =
    SaveMenuItem(serviceItem(iconType), SaveTarget.Playlist(playlistId), download)

fun isPlaylistSaved(context: Context, playlistId: String): Boolean = OfflineStore(context).isSaved(SaveTarget.Playlist(playlistId))

private fun saveItemLike(downloadItem: ByteArray, iconType: Long): SaveMenuItem? {
    val target = command(downloadItem)?.let(::target) ?: return null
    return SaveMenuItem(serviceItem(iconType, checkNotNull(Proto.bytes(downloadItem, SERVICE_ITEM))), target)
}

// Without a command a tap only closes the menu, so a menu the app rebuilds from saved state does nothing.
// The renderer it is shaped like can be the placeholder shown while a download's state loads, which is greyed out.
private fun serviceItem(iconType: Long, renderer: ByteArray = ByteArray(0)): ByteArray {
    val run = Proto.Writer().string(RUN_TEXT, SaveToDeviceStrings.saveToDevice)
    val text = Proto.Writer().message(TEXT_RUNS, run).toByteArray()
    val icon = Proto.Writer().number(ICON_TYPE, iconType).toByteArray()
    val item =
        Proto.replace(renderer, mapOf(ITEM_TEXT to text, ITEM_ICON to icon, ITEM_COMMAND to null, ITEM_DISABLED to null))
    return Proto.Writer().bytes(SERVICE_ITEM, item).toByteArray()
}

private fun command(item: ByteArray): ByteArray? = Proto.bytes(item, SERVICE_ITEM)?.let { Proto.bytes(it, ITEM_COMMAND) }

private fun target(command: ByteArray): SaveTarget? =
    Proto.bytes(command, OFFLINE_VIDEO_ENDPOINT)?.let(::endpointId)?.let(SaveTarget::Video)
        ?: Proto.bytes(command, OFFLINE_PLAYLIST_ENDPOINT)?.let(::endpointId)?.let(SaveTarget::Playlist)

private fun endpointId(endpoint: ByteArray): String? =
    Proto.string(endpoint, OFFLINE_ENDPOINT_ID)
        ?: Proto.string(endpoint, ENDPOINT_ENTITY_KEY)?.let { key ->
            try {
                Proto.string(Base64.decode(key, Base64.URL_SAFE), ENTITY_KEY_ID)
            } catch (exception: IllegalArgumentException) {
                null
            }
        }

fun register(message: Any, item: SaveMenuItem) {
    items[message] = item
}

/**
 * Saves when [message] is a Save to device item; called after the menu closed for a tapped item. [run] runs a command
 * of the app.
 */
fun onMenuItemClick(message: Any?, activity: Activity?, run: (ByteArray) -> Unit) {
    val item = message?.let(items::get) ?: return
    if (activity != null) request(activity, item.target, item.download?.let { { run(it) } })
}

/** Saves a playlist, which [download] downloads first unless it is downloaded. */
fun savePlaylist(activity: Activity, playlistId: String, download: () -> Unit) =
    request(activity, SaveTarget.Playlist(playlistId), download)
