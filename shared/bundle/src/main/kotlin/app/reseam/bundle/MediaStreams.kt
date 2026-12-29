// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import java.io.OutputStream
import kotlin.concurrent.thread

/**
 * Saves what [write] produces as [filename] on a background thread: into the SAF tree a
 * `content://` [folder] names, or the public [kind] folder with [folder] as a subdirectory, from
 * Android 10, and there in [subfolder] if given. [write] returns false when it has nothing to save, and the file is removed. Returns
 * false only when nothing could be started.
 */
fun Context.saveMediaContent(
    folder: String,
    filename: String,
    mimeType: String,
    kind: MediaKind,
    subfolder: String? = null,
    write: (OutputStream) -> Boolean,
): Boolean {
    if (!folder.trim().startsWith("content://") && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    thread(name = "reseam-download") { writeMedia(folder, filename, mimeType, kind, subfolder, write) }
    return true
}

/** The write behind [saveMediaContent] and [saveMediaNow], on the calling thread. */
internal fun Context.writeMedia(
    folder: String,
    filename: String,
    mimeType: String,
    kind: MediaKind,
    subfolder: String?,
    write: (OutputStream) -> Boolean,
): SaveResult {
    val target = folder.trim()
    val resolver = applicationContext.contentResolver
    return when {
        target.startsWith("content://") -> writeToTree(resolver, Uri.parse(target), subfolder, filename, mimeType, write)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
            writeToMediaStore(resolver, kind, listOfNotNull(target.ifEmpty { null }, subfolder).joinToString("/"), filename, mimeType, write)
        else -> SaveResult.FOLDER_UNAVAILABLE
    }
}

private val subfolderLock = Any()

private fun writeToTree(
    resolver: ContentResolver,
    tree: Uri,
    subfolder: String?,
    filename: String,
    mimeType: String,
    write: (OutputStream) -> Boolean,
): SaveResult =
    resolver.write(
        filename,
        create = {
            val root = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            // Downloads that start together would each create the folder.
            val parent = if (subfolder == null) root else synchronized(subfolderLock) { resolver.childFolder(tree, root, subfolder) }
            DocumentsContract.createDocument(resolver, parent, mimeType, filename)
        },
        delete = { DocumentsContract.deleteDocument(resolver, it) },
        write = write,
    )

/** Publishes the file only once it is complete, so the gallery never indexes a partial one. */
private fun writeToMediaStore(
    resolver: ContentResolver,
    kind: MediaKind,
    folder: String,
    filename: String,
    mimeType: String,
    write: (OutputStream) -> Boolean,
): SaveResult =
    resolver.write(
        filename,
        create = {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, if (folder.isEmpty()) kind.publicDir else "${kind.publicDir}/$folder")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            resolver.insert(kind.collection, values)
        },
        publish = { resolver.update(it, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null) },
        delete = { resolver.delete(it, null, null) },
        write = write,
    )

private fun ContentResolver.write(
    filename: String,
    create: () -> Uri?,
    publish: (Uri) -> Unit = {},
    delete: (Uri) -> Unit,
    write: (OutputStream) -> Boolean,
): SaveResult {
    val file =
        runCatching { checkNotNull(create()) { "No file was created" } }
            .onFailure { Logger.error(it) { "Creating $filename failed" } }
            .getOrNull() ?: return SaveResult.FOLDER_UNAVAILABLE
    val saved =
        runCatching {
            // A failed stream close must not turn a completed save into a failure.
            checkNotNull(openOutputStream(file)) { "openOutputStream returned null for $file" }
                .useReleasing({ runCatching { close() } }, write)
                .also { if (it) publish(file) }
        }.onFailure { Logger.error(it) { "Saving $filename failed" } }.getOrDefault(false)
    if (saved) return SaveResult.SAVED
    runCatching { delete(file) }.onFailure { Logger.error(it) { "Removing the unfinished $filename failed" } }
    return SaveResult.FAILED
}
