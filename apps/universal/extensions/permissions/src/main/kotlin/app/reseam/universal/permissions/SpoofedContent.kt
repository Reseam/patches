// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedContent")
@file:Suppress("unused")

package app.reseam.universal.permissions

import android.content.ContentProviderOperation
import android.content.ContentProviderResult
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.res.AssetFileDescriptor
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import app.reseam.runtime.Export
import java.io.FileNotFoundException
import java.io.InputStream

/** Stand-in contacts, one `name=number` per line, filled in while patching. */
@Export external fun dummyContacts(): String

/** Stand-in calls, one `name=number` or `number` per line, filled in while patching. */
@Export external fun dummyCalls(): String

/** When the app was patched, filled in while patching: the stand-in calls happened before it. */
@Export external fun standInTime(): Long

@Export
fun query(resolver: ContentResolver, uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? =
    if (readsStandIn(uri.authority)) standInCursor(uri, projection, selection, selectionArgs, sortOrder)
    else resolver.query(uri, projection, selection, selectionArgs, sortOrder)

@Export(name = "queryCancellable")
fun query(resolver: ContentResolver, uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?, signal: CancellationSignal?): Cursor? =
    if (readsStandIn(uri.authority)) standInCursor(uri, projection, selection, selectionArgs, sortOrder)
    else resolver.query(uri, projection, selection, selectionArgs, sortOrder, signal)

@Export(name = "queryWithArgs")
fun query(resolver: ContentResolver, uri: Uri, projection: Array<String>?, queryArgs: Bundle?, signal: CancellationSignal?): Cursor? =
    if (readsStandIn(uri.authority)) standInCursor(uri, projection, queryArgs)
    else resolver.query(uri, projection, queryArgs, signal)

@Export
fun insert(resolver: ContentResolver, uri: Uri, values: ContentValues?): Uri? =
    write(uri.authority, { ContentUris.withAppendedId(uri, 0) }) { resolver.insert(uri, values) }

@Export
fun bulkInsert(resolver: ContentResolver, uri: Uri, values: Array<ContentValues>): Int =
    write(uri.authority, { values.size }) { resolver.bulkInsert(uri, values) }

@Export
fun update(resolver: ContentResolver, uri: Uri, values: ContentValues?, where: String?, selectionArgs: Array<String>?): Int =
    write(uri.authority, { 0 }) { resolver.update(uri, values, where, selectionArgs) }

@Export
fun delete(resolver: ContentResolver, uri: Uri, where: String?, selectionArgs: Array<String>?): Int =
    write(uri.authority, { 0 }) { resolver.delete(uri, where, selectionArgs) }

@Export
fun applyBatch(resolver: ContentResolver, authority: String, operations: ArrayList<ContentProviderOperation>): Array<ContentProviderResult> =
    write(authority, { operations.map(::standInResult).toTypedArray() }) { resolver.applyBatch(authority, operations) }

internal fun standInResult(operation: ContentProviderOperation) =
    if (operation.isInsert) ContentProviderResult(ContentUris.withAppendedId(operation.uri, 0)) else ContentProviderResult(0)

/** The stand-in data never changes, so the app gets no observer for it. */
@Export
fun registerContentObserver(resolver: ContentResolver, uri: Uri, notifyForDescendants: Boolean, observer: ContentObserver) {
    if (!readsStandIn(uri.authority)) resolver.registerContentObserver(uri, notifyForDescendants, observer)
}

@Export
@Throws(FileNotFoundException::class)
fun openInputStream(resolver: ContentResolver, uri: Uri): InputStream? =
    if (readsStandIn(uri.authority)) noFile(uri) else resolver.openInputStream(uri)

@Export
@Throws(FileNotFoundException::class)
fun openFileDescriptor(resolver: ContentResolver, uri: Uri, mode: String): ParcelFileDescriptor? =
    if (readsStandIn(uri.authority)) noFile(uri) else resolver.openFileDescriptor(uri, mode)

@Export
@Throws(FileNotFoundException::class)
fun openAssetFileDescriptor(resolver: ContentResolver, uri: Uri, mode: String): AssetFileDescriptor? =
    if (readsStandIn(uri.authority)) noFile(uri) else resolver.openAssetFileDescriptor(uri, mode)

private fun noFile(uri: Uri): Nothing = throw FileNotFoundException("No content for $uri")
