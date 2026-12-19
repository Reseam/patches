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
    val target = folder.trim()
    val resolver = applicationContext.contentResolver
    val save: () -> Unit = when {
        target.startsWith("content://") -> { -> writeToTree(resolver, Uri.parse(target), subfolder, filename, mimeType, write) }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> { ->
            writeToMediaStore(resolver, kind, listOfNotNull(target.ifEmpty { null }, subfolder).joinToString("/"), filename, mimeType, write)
        }
        else -> return false
    }
    thread(name = "reseam-download") { runCatching(save).onFailure { Logger.error(it) { "Saving $filename failed" } } }
    return true
}

private val subfolderLock = Any()

private fun writeToTree(resolver: ContentResolver, tree: Uri, subfolder: String?, filename: String, mimeType: String, write: (OutputStream) -> Boolean) {
    val root = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    // Downloads that start together would each create the folder.
    val parent = if (subfolder == null) root else synchronized(subfolderLock) { resolver.childFolder(tree, root, subfolder) }
    val file = checkNotNull(DocumentsContract.createDocument(resolver, parent, mimeType, filename)) { "createDocument returned null for $filename" }
    if (!resolver.fill(file, filename, write)) DocumentsContract.deleteDocument(resolver, file)
}

/** Publishes the file only once it is complete, so the gallery never indexes a partial one. */
private fun writeToMediaStore(
    resolver: ContentResolver,
    kind: MediaKind,
    folder: String,
    filename: String,
    mimeType: String,
    write: (OutputStream) -> Boolean,
) {
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
        put(MediaStore.MediaColumns.RELATIVE_PATH, if (folder.isEmpty()) kind.publicDir else "${kind.publicDir}/$folder")
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val item = checkNotNull(resolver.insert(kind.collection, values)) { "The media store refused $filename" }
    if (resolver.fill(item, filename, write)) {
        resolver.update(item, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
    } else {
        resolver.delete(item, null, null)
    }
}

private fun ContentResolver.fill(target: Uri, filename: String, write: (OutputStream) -> Boolean): Boolean =
    runCatching {
        // A failed stream close must not turn a completed save into a failure.
        checkNotNull(openOutputStream(target)) { "openOutputStream returned null for $target" }
            .useReleasing({ runCatching { close() } }, write)
    }.getOrElse {
        Logger.error(it) { "Saving $filename failed" }
        false
    }
