// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.savetodevice

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import app.reseam.savetodevice.settings.SaveToDeviceSettings

private const val MAX_NAME = 120
private val UNSAFE_NAME = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

/** The chosen save folder, while the app still holds write access to it. */
fun saveFolder(context: Context): Uri? =
    SaveToDeviceSettings.saveFolder.value
        .takeIf { it.startsWith("content://") }
        ?.let(Uri::parse)
        ?.takeIf { folder -> context.contentResolver.persistedUriPermissions.any { it.uri == folder && it.isWritePermission } }

/** The document of a folder tree's root, which new files are created in. */
fun Uri.treeRoot(): Uri = DocumentsContract.buildDocumentUriUsingTree(this, DocumentsContract.getTreeDocumentId(this))

fun safeFileName(title: String): String =
    title.replace(UNSAFE_NAME, "_").trim().trimEnd('.').take(MAX_NAME).ifEmpty { "_" }
