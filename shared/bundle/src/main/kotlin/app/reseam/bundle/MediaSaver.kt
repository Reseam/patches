// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.InputStream
import java.io.OutputStream

/** Where media apps look for each kind of media. */
enum class MediaKind(val publicDir: String) {
    IMAGE(Environment.DIRECTORY_PICTURES),
    VIDEO(Environment.DIRECTORY_MOVIES),
    AUDIO(Environment.DIRECTORY_MUSIC),
    ;

    val collection: Uri
        get() = when (this) {
            IMAGE -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
}

enum class SaveResult {
    SAVED,
    /** The file could not be created: the picked folder is gone or closed to the app. */
    FOLDER_UNAVAILABLE,
    /** The download or the write failed, and the unfinished file is removed. */
    FAILED,
}

/** Writes a downloaded body to its file, so a save can repair what the server sent. */
typealias MediaCopy = (InputStream, OutputStream) -> Unit

/**
 * Saves [url] as [filename] where the gallery indexes it: into the SAF tree the user picked (a
 * `content://` [folder]), or the public [kind] folder with [folder] as a subdirectory, and there in
 * [subfolder] if given. A SAF write streams on a background thread; the rest go through [DownloadManager] with a completion
 * notification, unless a [copy] has to see the body, which streams into the media store instead.
 * Returns false only when nothing could be started.
 */
fun Context.saveMedia(
    folder: String,
    url: String,
    filename: String,
    mimeType: String,
    kind: MediaKind,
    headers: Map<String, String> = emptyMap(),
    subfolder: String? = null,
    notificationDescription: String? = null,
    copy: MediaCopy? = null,
): Boolean {
    val target = folder.trim()
    if (target.startsWith("content://") || (copy != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)) {
        return saveMediaContent(target, filename, mimeType, kind, subfolder) { output -> download(url, headers, filename, output, copy ?: plainCopy) }
    }
    val manager = getSystemService(DownloadManager::class.java) ?: return false
    val relative = listOfNotNull(target.ifEmpty { null }, subfolder, filename).joinToString("/")
    val request =
        DownloadManager.Request(Uri.parse(url)).apply {
            setTitle(filename)
            notificationDescription?.let(::setDescription)
            setMimeType(mimeType)
            headers.forEach { (name, value) -> addRequestHeader(name, value) }
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(kind.publicDir, relative)
        }
    manager.enqueue(request)
    return true
}

/**
 * Saves [url] where [saveMedia] would, but writes the file itself, on the calling thread, and returns how it went.
 * Before Android 10 it can only write to a folder the user picked.
 */
fun Context.saveMediaNow(
    folder: String,
    url: String,
    filename: String,
    mimeType: String,
    kind: MediaKind,
    headers: Map<String, String> = emptyMap(),
    subfolder: String? = null,
    copy: MediaCopy? = null,
): SaveResult = writeMedia(folder, filename, mimeType, kind, subfolder) { output -> download(url, headers, filename, output, copy ?: plainCopy) }

private val plainCopy: MediaCopy = { input, output -> input.copyTo(output, 16 * 1024) }

private fun download(url: String, headers: Map<String, String>, filename: String, output: OutputStream, copy: MediaCopy): Boolean =
    openHttp(url) {
        requestMethod = "GET"
        headers.forEach { (name, value) -> setRequestProperty(name, value) }
        connectTimeout = 15000
        readTimeout = 30000
        connect()
        if (responseCode !in 200..299) {
            Logger.error { "HTTP $responseCode fetching $filename" }
            return@openHttp false
        }
        inputStream.useReleasing({ runCatching { close() } }) { input ->
            copy(input, output)
            output.flush()
        }
        true
    }
