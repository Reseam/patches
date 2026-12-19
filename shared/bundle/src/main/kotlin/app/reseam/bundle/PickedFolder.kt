// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.IOException

/** The files directly in [folder], a SAF tree the user picked in settings, by display name. */
fun Context.pickedFolderFiles(folder: String): Map<String, Uri> {
    if (folder.isEmpty()) return emptyMap()
    return runCatching {
        val tree = Uri.parse(folder)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        contentResolver.query(children, columns, null, null, null)?.use { rows ->
            buildMap {
                while (rows.moveToNext()) put(rows.getString(1), DocumentsContract.buildDocumentUriUsingTree(tree, rows.getString(0)))
            }
        }.orEmpty()
    }.getOrDefault(emptyMap())
}

/** The folder named [name] in [parent], a folder of the SAF [tree], created when missing. */
fun ContentResolver.childFolder(tree: Uri, parent: Uri, name: String): Uri {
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
