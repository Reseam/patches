// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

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
