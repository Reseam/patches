// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import app.reseam.bundle.Logger
import app.reseam.bundle.ProgressNotifications
import app.reseam.bundle.childFolder
import app.reseam.savetodevice.safeFileName
import app.reseam.savetodevice.settings.SaveToDeviceStrings
import app.reseam.savetodevice.treeRoot
import app.reseam.youtubesavetodevice.settings.YouTubeSaveToDeviceStrings

internal fun savePlaylist(
    context: Context,
    store: OfflineStore,
    notifications: ProgressNotifications,
    id: Int,
    tree: Uri,
    target: SaveTarget.Playlist,
): SaveResult {
    val pending = PendingSaves(context)
    val playlist = store.playlist(target.id)
    if (playlist == null || playlist.videos.isEmpty())
        return notifications.failure(id, target.id, YouTubeSaveToDeviceStrings.saveFailedIncomplete)
    val folder =
        try {
            context.contentResolver.childFolder(tree, tree.treeRoot(), safeFileName(playlist.title))
        } catch (exception: Exception) {
            Logger.error(exception) { "Could not create the folder for ${playlist.title}" }
            return notifications.failure(id, playlist.title, SaveToDeviceStrings.saveFailedFolder)
        }
    val total = playlist.videos.size
    var saved = 0
    playlist.videos.forEachIndexed { index, video ->
        notifications.progress(id, playlist.title, YouTubeSaveToDeviceStrings.savingProgress(index + 1, total), index.toFloat() / total)
        val isSaved =
            pending.hasSavedSong(target, video.videoId) ||
                save(context, store, notifications, notifications.newId(), video, folder, index + 1 to total) != null
        if (isSaved) {
            saved++
            pending.addSavedSong(target, video.videoId)
        }
    }
    notifications.savedFolder(id, YouTubeSaveToDeviceStrings.savedCount(saved), folder)
    val message =
        if (saved == playlist.size) SaveToDeviceStrings.saved(playlist.title) else YouTubeSaveToDeviceStrings.savedCount(saved)
    return SaveResult(saved = saved == total, message)
}

private fun ProgressNotifications.savedFolder(id: Int, text: String, folder: Uri) =
    finished(
        id,
        text,
        Intent(Intent.ACTION_VIEW).setDataAndType(folder, DocumentsContract.Document.MIME_TYPE_DIR),
        SaveToDeviceStrings.open,
    )
