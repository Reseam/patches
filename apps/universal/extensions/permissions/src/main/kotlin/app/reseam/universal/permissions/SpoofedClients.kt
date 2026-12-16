// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedClients")
@file:Suppress("unused")

package app.reseam.universal.permissions

import android.content.ContentProviderClient
import android.content.ContentProviderOperation
import android.content.ContentProviderResult
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.RemoteException
import app.reseam.runtime.Export

/** A client of a spoofed provider talks to the stand-in provider instead, which Android lets the app reach. */
@Export
fun acquireContentProviderClient(resolver: ContentResolver, uri: Uri): ContentProviderClient? =
    resolver.acquireContentProviderClient(standInUri(uri))

@Export(name = "acquireContentProviderClientOf")
fun acquireContentProviderClient(resolver: ContentResolver, name: String): ContentProviderClient? =
    resolver.acquireContentProviderClient(standInAuthority(name))

@Export
fun acquireUnstableContentProviderClient(resolver: ContentResolver, uri: Uri): ContentProviderClient? =
    resolver.acquireUnstableContentProviderClient(standInUri(uri))

@Export(name = "acquireUnstableContentProviderClientOf")
fun acquireUnstableContentProviderClient(resolver: ContentResolver, name: String): ContentProviderClient? =
    resolver.acquireUnstableContentProviderClient(standInAuthority(name))

/*
 * A client only accepts URIs of its own provider's authority, so the calls of a stand-in provider's client, which
 * name the spoofed provider, are answered here and never reach it.
 */

@Export
@Throws(RemoteException::class)
fun query(client: ContentProviderClient, uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? =
    if (readsStandIn(uri.authority)) standInCursor(uri, projection, selection, selectionArgs, sortOrder)
    else client.query(uri, projection, selection, selectionArgs, sortOrder)

@Export(name = "queryCancellable")
@Throws(RemoteException::class)
fun query(client: ContentProviderClient, uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?, signal: CancellationSignal?): Cursor? =
    if (readsStandIn(uri.authority)) standInCursor(uri, projection, selection, selectionArgs, sortOrder)
    else client.query(uri, projection, selection, selectionArgs, sortOrder, signal)

@Export(name = "queryWithArgs")
@Throws(RemoteException::class)
fun query(client: ContentProviderClient, uri: Uri, projection: Array<String>?, queryArgs: Bundle?, signal: CancellationSignal?): Cursor? =
    if (readsStandIn(uri.authority)) standInCursor(uri, projection, queryArgs) else client.query(uri, projection, queryArgs, signal)

@Export
@Throws(RemoteException::class)
fun insert(client: ContentProviderClient, uri: Uri, values: ContentValues?): Uri? =
    write(uri.authority, { ContentUris.withAppendedId(uri, 0) }) { client.insert(uri, values) }

@Export
@Throws(RemoteException::class)
fun bulkInsert(client: ContentProviderClient, uri: Uri, values: Array<ContentValues>): Int =
    write(uri.authority, { values.size }) { client.bulkInsert(uri, values) }

@Export
@Throws(RemoteException::class)
fun update(client: ContentProviderClient, uri: Uri, values: ContentValues?, where: String?, selectionArgs: Array<String>?): Int =
    write(uri.authority, { 0 }) { client.update(uri, values, where, selectionArgs) }

@Export
@Throws(RemoteException::class)
fun delete(client: ContentProviderClient, uri: Uri, where: String?, selectionArgs: Array<String>?): Int =
    write(uri.authority, { 0 }) { client.delete(uri, where, selectionArgs) }

@Export
fun applyBatch(client: ContentProviderClient, operations: ArrayList<ContentProviderOperation>): Array<ContentProviderResult> {
    val authority = operations.firstOrNull()?.uri?.authority
    return write(authority, { operations.map(::standInResult).toTypedArray() }) { client.applyBatch(operations) }
}
