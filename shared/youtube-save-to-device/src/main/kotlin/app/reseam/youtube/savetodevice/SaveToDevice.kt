// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SaveToDevice")

package app.reseam.youtube.savetodevice

import android.app.Activity
import android.content.Context
import android.net.Uri
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.showToast
import app.reseam.youtubesavetodevice.settings.SaveToDeviceSettings
import app.reseam.youtubesavetodevice.settings.SaveToDeviceStrings
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

// The offline store's media status once every stream of a download is stored, and the ones the app does not retry.
private const val COMPLETE = "COMPLETE"
private val FAILED =
    setOf("FAILED_UNKNOWN", "NO_STORAGE_ERROR", "DISK_IO_ERROR", "CANNOT_OFFLINE", "CONTENT_VERIFICATION_FAILED", "STREAM_CORRUPT")

// The app's own removal of a download, which asks nothing, once the app has made it. Run on the main thread.
private var removeVideo: ((String) -> Unit)? = null
private var removePlaylist: ((String) -> Unit)? = null

private val resumed = AtomicBoolean()

// Several songs can each report a playlist complete; it is saved once.
private val saving: MutableSet<SaveTarget> = ConcurrentHashMap.newKeySet()

// The save whose download is being started. Downloads are started on the main thread.
private var starting: SaveTarget? = null

/** Sets how the app removes a download, and removes the saved ones that it could not remove before. */
fun removeVideosWith(remove: (String) -> Unit) = postToMainThread {
    removeVideo = remove
    removeSaved()
}

fun removePlaylistsWith(remove: (String) -> Unit) = postToMainThread {
    removePlaylist = remove
    removeSaved()
}

private fun removeSaved() {
    val pending = PendingSaves(YouTubeContext.applicationContext)
    for (target in pending.saved) {
        val remove =
            when (target) {
                is SaveTarget.Video -> removeVideo
                is SaveTarget.Playlist -> removePlaylist
            }
        if (remove == null) continue
        remove(target.id)
        pending.remove(target)
    }
}

/** Finishes what an earlier run of the app left, when the app opens. */
@Export
fun resumeSaves() {
    if (!resumed.compareAndSet(false, true)) return
    val context = YouTubeContext.applicationContext
    runInOrder {
        val pending = PendingSaves(context)
        pending.files.forEach { deleteUnfinished(context, pending, it) }
        val store = OfflineStore(context)
        pending.waiting.forEach {
            if (it !in store) pending.remove(it) else if (store.isDownloaded(it, pending::hasFailed)) savePending(context, pending, it)
        }
        pending.requested.forEach {
            if (it !in store || store.isDownloaded(it, pending::hasFailed)) pending.removeRequested(it)
        }
    }
}

@Export
fun onDownloadStatus(videoId: String?, status: String?) {
    if (videoId == null) return
    val context = YouTubeContext.applicationContext
    val pending = PendingSaves(context)
    val video = SaveTarget.Video(videoId)
    when (status) {
        COMPLETE ->
            if (video in pending.waiting) savePending(context, pending, video)
            else runInOrder { saveNewDownload(context, pending, video) }
        in FAILED -> {
            pending.removeRequested(video)
            if (video in pending.waiting) {
                pending.remove(video)
                showToast(SaveToDeviceStrings.saveFailedDownload)
            }
        }
        else -> return
    }
    val waiting = pending.waiting.filterIsInstance<SaveTarget.Playlist>()
    val requested = pending.requested.filterIsInstance<SaveTarget.Playlist>()
    if (waiting.isEmpty() && requested.isEmpty()) return
    if (status in FAILED) pending.addFailed(videoId)
    runInOrder {
        val store = OfflineStore(context)
        waiting
            .filter { it in pending.waiting && store.isDownloaded(it, pending::hasFailed) }
            .forEach { savePending(context, pending, it) }
        requested.filter { store.isDownloaded(it, pending::hasFailed) }.forEach(pending::removeRequested)
    }
}

// The app also downloads by itself, and reports a stored download complete again when it refreshes it. Only a download
// the user started, alone or in a playlist, is new.
private fun saveNewDownload(context: Context, pending: PendingSaves, video: SaveTarget.Video) {
    val started =
        pending.removeRequested(video) ||
            pending.requested.any { it is SaveTarget.Playlist && OfflineStore(context).inPlaylist(it, video.id) }
    if (started && video !in pending && SaveToDeviceSettings.saveNewDownloads.value)
        saveFolder(context)?.let { enqueue(context, it, video) }
}

/**
 * A download the user starts. One that a save does not start is kept in the app, whatever was asked before, and is
 * saved when it finishes if Save new downloads is on then.
 */
fun onVideoDownloadRequested(videoId: String) = keep(SaveTarget.Video(videoId))

fun onPlaylistDownloadRequested(playlistId: String) = keep(SaveTarget.Playlist(playlistId))

private fun keep(target: SaveTarget) {
    if (target == starting) return
    val pending = PendingSaves(YouTubeContext.applicationContext)
    pending.remove(target)
    pending.addRequested(target)
}

// A download whose save fails stays in the app, where it can be saved again.
private fun savePending(context: Context, pending: PendingSaves, target: SaveTarget) {
    val tree = saveFolder(context)
    if (tree == null) {
        pending.remove(target)
        showToast(SaveToDeviceStrings.saveFailedFolder)
        return
    }
    if (!saving.add(target)) return
    enqueue(context, tree, target) { result ->
        showToast(result.message)
        // A download the user has asked to keep since is no longer pending.
        if (!result.saved) pending.remove(target) else if (target in pending) pending.markSaved(target)
        saving -= target
        postToMainThread(::removeSaved)
    }
}

/**
 * Saves [target] into the save folder, which is chosen first when there is none yet. A target that is not downloaded is
 * saved once the download that [download] starts completes, and then removed from the app. Menus can be older than the
 * download they are about.
 */
internal fun request(activity: Activity, target: SaveTarget, download: (() -> Unit)?) = withSaveFolder(activity) { context, tree ->
    val pending = PendingSaves(context)
    val store = OfflineStore(context)
    when {
        target in pending && target in store -> showToast(SaveToDeviceStrings.alreadySaving)
        store.isSaved(target) -> {
            showToast(SaveToDeviceStrings.savingToDevice)
            enqueue(context, tree, target) { showToast(it.message) }
        }
        download == null || target in store -> showToast(SaveToDeviceStrings.saveFailedIncomplete)
        else -> {
            pending.add(target)
            showToast(SaveToDeviceStrings.savingAfterDownload)
            starting = target
            download()
            starting = null
        }
    }
}

private fun withSaveFolder(activity: Activity, save: (Context, Uri) -> Unit) {
    val context = activity.applicationContext
    saveFolder(context)?.let { return save(context, it) }
    SaveToDeviceSettings.saveFolder.pick(activity) { saveFolder(context)?.let { save(context, it) } }
}

// The chosen folder while the app still holds write access to it.
private fun saveFolder(context: Context): Uri? {
    val folder = SaveToDeviceSettings.saveFolder.value.takeIf { it.startsWith("content://") }?.let(Uri::parse)
    return folder?.takeIf { uri ->
        context.contentResolver.persistedUriPermissions.any { it.uri == uri && it.isWritePermission }
    }
}
