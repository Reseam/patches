// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import app.reseam.bundle.Logger
import app.reseam.bundle.ProgressNotifications
import app.reseam.savetodevice.COPY_BUFFER
import app.reseam.savetodevice.Tags
import app.reseam.savetodevice.Track
import app.reseam.savetodevice.coverOf
import app.reseam.savetodevice.failureReason
import app.reseam.savetodevice.mp4Tracks
import app.reseam.savetodevice.safeFileName
import app.reseam.savetodevice.saveFailed
import app.reseam.savetodevice.saveNotifications
import app.reseam.savetodevice.saved
import app.reseam.savetodevice.settings.SaveToDeviceStrings
import app.reseam.savetodevice.treeRoot
import app.reseam.savetodevice.writeMp4
import app.reseam.youtubesavetodevice.settings.SaveFormatSettings
import app.reseam.youtubesavetodevice.settings.YouTubeSaveToDeviceStrings
import java.io.FileNotFoundException
import java.util.concurrent.Executors

internal sealed interface SaveTarget {
    val id: String

    data class Video(override val id: String) : SaveTarget

    data class Playlist(override val id: String) : SaveTarget
}

/** How a save ended, with the [message] that tells the user. */
internal class SaveResult(val saved: Boolean, val message: String)

private val executor = Executors.newSingleThreadExecutor { Thread(it, "reseam-save-to-device") }

/** Runs [work] on one background thread, after the work given before. */
internal fun runInOrder(work: () -> Unit) = executor.execute {
    // An exception leaving an executor thread would end the app's process.
    try {
        work()
    } catch (exception: Exception) {
        Logger.error(exception) { "Could not read the offline library" }
    }
}

/** Saves into the save folder [tree], in the order asked. */
internal fun enqueue(context: Context, tree: Uri, target: SaveTarget, onFinished: (SaveResult) -> Unit = {}) {
    val notifications = saveNotifications(context)
    executor.execute {
        val id = notifications.newId()
        val result =
            try {
                val store = OfflineStore(context)
                when (target) {
                    is SaveTarget.Video -> saveVideo(context, store, notifications, id, tree, target.id)
                    is SaveTarget.Playlist -> savePlaylist(context, store, notifications, id, tree, target)
                }
            } catch (exception: Exception) {
                Logger.error(exception) { "Could not read the offline library" }
                notifications.failure(id, target.id, null)
            }
        onFinished(result)
    }
}

private fun saveVideo(
    context: Context,
    store: OfflineStore,
    notifications: ProgressNotifications,
    id: Int,
    tree: Uri,
    videoId: String,
): SaveResult {
    val video = store.video(videoId) ?: return notifications.failure(id, videoId, YouTubeSaveToDeviceStrings.saveFailedIncomplete)
    val document =
        save(context, store, notifications, id, video, tree.treeRoot(), null)
            ?: return SaveResult(saved = false, SaveToDeviceStrings.saveFailed(video.title))
    notifications.saved(id, video.title, document, context.contentResolver.getType(document))
    return SaveResult(saved = true, SaveToDeviceStrings.saved(video.title))
}

/** The saved document, or null after posting why it failed. */
internal fun save(
    context: Context,
    store: OfflineStore,
    notifications: ProgressNotifications,
    id: Int,
    video: SavedVideo,
    parent: Uri,
    track: Pair<Int, Int>?,
): Uri? {
    val resolver = context.contentResolver
    val pending = PendingSaves(context)
    var document: Uri? = null
    var streams = emptyList<CachedStream>()
    try {
        if (track == null) notifications.progress(id, video.title, SaveToDeviceStrings.saving(video.title), 0f)
        val mp3 = SaveFormatSettings.saveAs.value == "mp3"
        val container = if (mp3) Container.MP3 else Container.of(video.streams)
        val key = store.key
        val sources = if (mp3) listOf(video.streams.firstOrNull { it.mimeType.startsWith("audio/") } ?: video.streams.first()) else video.streams
        streams = sources.map { openStream(it, key) }
        val audioOnly = video.streams.all { it.mimeType.startsWith("audio/") }
        val name = safeFileName(if (audioOnly && video.artist != null) "${video.artist} - ${video.title}" else video.title)
        val created =
            DocumentsContract.createDocument(resolver, parent, container.mimeType(audioOnly), "$name.${container.extension(audioOnly)}")
                ?: throw FileNotFoundException("The save folder refused a new file")
        document = created
        pending.addFile(created)
        val onProgress: (Float) -> Unit = { fraction ->
            if (track == null) notifications.progress(id, video.title, SaveToDeviceStrings.saving(video.title), fraction)
        }
        fun tags() = Tags(video.title, video.artist, video.album, track, coverOf(video.cover?.readBytes()))
        val output = resolver.openOutputStream(created, "w") ?: throw FileNotFoundException("No output stream")
        output.buffered(COPY_BUFFER).use { stream ->
            when (container) {
                Container.MP4 -> writeMp4(streams.flatMap(::tracks), stream, tags(), audioOnly, onProgress)
                Container.WEBM -> writeWebm(streams, stream, onProgress)
                Container.MP3 -> writeMp3(streams.single(), stream, tags(), onProgress)
            }
        }
        pending.removeFile(created)
        return created
    } catch (exception: Exception) {
        Logger.error(exception) { "Could not save ${video.videoId}" }
        document?.let { deleteUnfinished(context, pending, it) }
        notifications.saveFailed(id, video.title, reason(exception))
        return null
    } finally {
        streams.forEach(CachedStream::close)
    }
}

internal fun deleteUnfinished(context: Context, pending: PendingSaves, file: Uri) {
    runCatching { DocumentsContract.deleteDocument(context.contentResolver, file) }
    pending.removeFile(file)
}

private fun reason(exception: Exception): String? =
    if (exception is StreamCacheException) YouTubeSaveToDeviceStrings.saveFailedIncomplete else failureReason(exception)

internal fun ProgressNotifications.failure(id: Int, title: String, reason: String?): SaveResult {
    saveFailed(id, title, reason)
    return SaveResult(saved = false, SaveToDeviceStrings.saveFailed(title))
}

// A stream's tracks: a DASH stream carries one, a progressive file its video and audio together.
private fun tracks(stream: CachedStream): List<Track> = if (isWebm(stream)) listOf(webmTrack(stream)) else mp4Tracks(stream)
