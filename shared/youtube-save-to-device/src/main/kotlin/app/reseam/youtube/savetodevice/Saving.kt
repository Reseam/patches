// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import android.system.ErrnoException
import android.system.OsConstants
import app.reseam.bundle.Logger
import app.reseam.bundle.ProgressNotifications
import app.reseam.youtubesavetodevice.settings.SaveToDeviceSettings
import app.reseam.youtubesavetodevice.settings.SaveToDeviceStrings
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.concurrent.Executors

internal sealed interface SaveTarget {
    val id: String

    data class Video(override val id: String) : SaveTarget

    data class Playlist(override val id: String) : SaveTarget
}

/** How a save ended, with the [message] that tells the user. */
internal class SaveResult(val saved: Boolean, val message: String)

private val executor = Executors.newSingleThreadExecutor { Thread(it, "reseam-save-to-device") }
private val UNSAFE_NAME = Regex("""[\\/:*?"<>|\p{Cntrl}]""")
private const val MAX_NAME = 120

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
                notifications.saveFailed(id, target.id, null)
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
    val video = store.video(videoId) ?: return notifications.saveFailed(id, videoId, SaveToDeviceStrings.saveFailedIncomplete)
    val document =
        save(context, store, notifications, id, video, tree.root(), null)
            ?: return SaveResult(saved = false, SaveToDeviceStrings.saveFailed(video.title))
    notifications.saved(id, video.title, document, context.contentResolver.getType(document))
    return SaveResult(saved = true, SaveToDeviceStrings.saved(video.title))
}

private fun savePlaylist(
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
        return notifications.saveFailed(id, target.id, SaveToDeviceStrings.saveFailedIncomplete)
    val folder =
        try {
            context.contentResolver.childFolder(tree, tree.root(), fileName(playlist.title))
        } catch (exception: Exception) {
            Logger.error(exception) { "Could not create the folder for ${playlist.title}" }
            return notifications.saveFailed(id, playlist.title, SaveToDeviceStrings.saveFailedFolder)
        }
    val total = playlist.videos.size
    var saved = 0
    playlist.videos.forEachIndexed { index, video ->
        notifications.progress(id, playlist.title, SaveToDeviceStrings.savingProgress(index + 1, total), index.toFloat() / total)
        val isSaved =
            pending.hasSavedSong(target, video.videoId) ||
                save(context, store, notifications, notifications.newId(), video, folder, index + 1 to total) != null
        if (isSaved) {
            saved++
            pending.addSavedSong(target, video.videoId)
        }
    }
    notifications.savedFolder(id, SaveToDeviceStrings.savedCount(saved), folder)
    val message =
        if (saved == playlist.size) SaveToDeviceStrings.saved(playlist.title) else SaveToDeviceStrings.savedCount(saved)
    return SaveResult(saved = saved == total, message)
}

/** The saved document, or null after posting why it failed. */
private fun save(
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
        val mp3 = SaveToDeviceSettings.saveAs.value == "mp3"
        val container = if (mp3) Container.MP3 else Container.of(video.streams)
        val key = store.key
        val sources = if (mp3) listOf(video.streams.firstOrNull { it.mimeType.startsWith("audio/") } ?: video.streams.first()) else video.streams
        streams = sources.map { openStream(it, key) }
        val audioOnly = video.streams.all { it.mimeType.startsWith("audio/") }
        val name = fileName(if (audioOnly && video.artist != null) "${video.artist} - ${video.title}" else video.title)
        val created =
            DocumentsContract.createDocument(resolver, parent, container.mimeType(audioOnly), "$name.${container.extension(audioOnly)}")
                ?: throw FileNotFoundException("The save folder refused a new file")
        document = created
        pending.addFile(created)
        val onProgress: (Float) -> Unit = { fraction ->
            if (track == null) notifications.progress(id, video.title, SaveToDeviceStrings.saving(video.title), fraction)
        }
        fun tags() = Tags(video.title, video.artist, video.album, track, cover(video.cover))
        val output = resolver.openOutputStream(created, "w") ?: throw FileNotFoundException("No output stream")
        output.buffered(COPY_BUFFER).use { stream ->
            when (container) {
                Container.MP4 -> writeMp4(streams, stream, tags(), audioOnly, onProgress)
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
    when {
        exception is StreamCacheException -> SaveToDeviceStrings.saveFailedIncomplete
        exception is UnsupportedFormatException -> SaveToDeviceStrings.saveFailedUnsupported
        exception is SecurityException || exception is FileNotFoundException -> SaveToDeviceStrings.saveFailedFolder
        generateSequence<Throwable>(exception) { it.cause }.any { (it as? ErrnoException)?.errno == OsConstants.ENOSPC } ->
            SaveToDeviceStrings.saveFailedSpace
        else -> null
    }

// Cover art as JPEG or PNG, the two image types MP4 metadata carries.
private fun cover(file: File?): Cover? {
    val bytes = file?.readBytes() ?: return null
    return when {
        bytes.startsWith(0xFF, 0xD8) -> Cover(bytes, png = false)
        bytes.startsWith(0x89, 0x50, 0x4E, 0x47) -> Cover(bytes, png = true)
        else -> {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val jpeg = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            bitmap.recycle()
            Cover(jpeg.toByteArray(), png = false)
        }
    }
}

private fun ByteArray.startsWith(vararg prefix: Int): Boolean =
    size >= prefix.size && prefix.indices.all { this[it] == prefix[it].toByte() }

private fun fileName(title: String): String =
    title.replace(UNSAFE_NAME, "_").trim().trimEnd('.').take(MAX_NAME).ifEmpty { "_" }

private fun Uri.root(): Uri = DocumentsContract.buildDocumentUriUsingTree(this, DocumentsContract.getTreeDocumentId(this))

// The folder named [name] in [parent], created when missing, so saving a playlist again fills the same folder.
private fun ContentResolver.childFolder(tree: Uri, parent: Uri, name: String): Uri {
    val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(parent))
    val projection =
        arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
    query(children, projection, null, null, null)?.use { rows ->
        while (rows.moveToNext()) {
            if (rows.getString(1) == name && rows.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR)
                return DocumentsContract.buildDocumentUriUsingTree(tree, rows.getString(0))
        }
    }
    return DocumentsContract.createDocument(this, parent, DocumentsContract.Document.MIME_TYPE_DIR, name)
        ?: throw IOException("Could not create $name")
}

private fun saveNotifications(context: Context) =
    ProgressNotifications(context, "reseam_save_to_device", SaveToDeviceStrings.notificationChannel)

private fun ProgressNotifications.saved(id: Int, title: String, document: Uri, mimeType: String?) =
    finished(id, SaveToDeviceStrings.saved(title), Intent(Intent.ACTION_VIEW).setDataAndType(document, mimeType), SaveToDeviceStrings.open)

private fun ProgressNotifications.savedFolder(id: Int, text: String, folder: Uri) =
    finished(
        id,
        text,
        Intent(Intent.ACTION_VIEW).setDataAndType(folder, DocumentsContract.Document.MIME_TYPE_DIR),
        SaveToDeviceStrings.open,
    )

private fun ProgressNotifications.saveFailed(id: Int, title: String, reason: String?): SaveResult {
    val message = SaveToDeviceStrings.saveFailed(title)
    failed(id, message, reason)
    return SaveResult(saved = false, message)
}
