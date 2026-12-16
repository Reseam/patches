// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.universal.permissions

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import app.reseam.runtime.Export

/**
 * Answers for spoofed providers where the app hands a URI to platform code instead of querying it itself, such as
 * the platform's loaders, and stands behind the clients the app gets for spoofed providers.
 */
@Export
class StandInProvider : ContentProvider() {
    override fun onCreate() = true

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor =
        standInCursor(originalUri(uri), projection, selection, selectionArgs, sortOrder)

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri = ContentUris.withAppendedId(originalUri(uri), 0)

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
}
