// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedProviders")
@file:Suppress("unused")

package app.reseam.universal.permissions

import android.Manifest.permission.ADD_VOICEMAIL
import android.Manifest.permission.READ_CALENDAR
import android.Manifest.permission.READ_CALL_LOG
import android.Manifest.permission.READ_CONTACTS
import android.Manifest.permission.READ_SMS
import android.Manifest.permission.READ_VOICEMAIL
import android.Manifest.permission.WRITE_CALENDAR
import android.Manifest.permission.WRITE_CALL_LOG
import android.Manifest.permission.WRITE_CONTACTS
import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.CalendarContract
import android.provider.CallLog
import android.provider.ContactsContract
import app.reseam.runtime.Export

/** The authority of the stand-in provider the patch adds to the manifest, filled in while patching. */
@Export external fun providerAuthority(): String

/** The permissions that let an app read and write a provider. */
private class Guard(val read: String, val write: String)

private val GUARDS = mapOf(
    ContactsContract.AUTHORITY to Guard(READ_CONTACTS, WRITE_CONTACTS),
    "contacts" to Guard(READ_CONTACTS, WRITE_CONTACTS),
    CallLog.AUTHORITY to Guard(READ_CALL_LOG, WRITE_CALL_LOG),
    "call_log_shadow" to Guard(READ_CALL_LOG, WRITE_CALL_LOG),
    "sms" to Guard(READ_SMS, "android.permission.WRITE_SMS"),
    "mms" to Guard(READ_SMS, "android.permission.WRITE_SMS"),
    "mms-sms" to Guard(READ_SMS, "android.permission.WRITE_SMS"),
    CalendarContract.AUTHORITY to Guard(READ_CALENDAR, WRITE_CALENDAR),
    "com.android.voicemail" to Guard(READ_VOICEMAIL, ADD_VOICEMAIL),
)

internal fun readsStandIn(authority: String?) = GUARDS[authority]?.let { usesStandIn(it.read) } == true

private fun writesStandIn(authority: String?) = GUARDS[authority]?.let { usesStandIn(it.write) } == true

/** Runs a write, and fakes its success when Android refuses a provider the app was told it may read or write. */
internal inline fun <T> write(authority: String?, standIn: () -> T, real: () -> T): T {
    if (writesStandIn(authority)) return standIn()
    return try {
        real()
    } catch (refused: SecurityException) {
        if (!readsStandIn(authority) && !writesStandIn(authority)) throw refused
        standIn()
    }
}

/**
 * [uri] on the stand-in provider when it names a spoofed provider: `content://<stand-in>/<authority>/<path>`.
 * Platform code the app hands a URI to, such as the platform's own loaders, then reads stand-in data.
 */
internal fun standInUri(uri: Uri): Uri {
    if (!readsStandIn(uri.authority)) return uri

    return uri.buildUpon().authority(providerAuthority()).path(null).appendPath(uri.authority)
        .apply { uri.pathSegments.forEach(::appendPath) }.build()
}

internal fun standInAuthority(authority: String): String = if (readsStandIn(authority)) providerAuthority() else authority

/** The spoofed provider's URI that [uri] on the stand-in provider stands for. */
internal fun originalUri(uri: Uri): Uri {
    if (uri.authority != providerAuthority()) return uri

    val path = uri.pathSegments
    return uri.buildUpon().authority(path.firstOrNull()).path(null).apply { path.drop(1).forEach(::appendPath) }.build()
}

internal fun standInCursor(uri: Uri, projection: Array<String>?, queryArgs: Bundle?): Cursor {
    val limit = queryArgs?.getInt(ContentResolver.QUERY_ARG_LIMIT, -1)?.takeIf { it >= 0 }
    val offset = queryArgs?.getInt(ContentResolver.QUERY_ARG_OFFSET, 0) ?: 0

    return standInCursor(
        uri,
        projection,
        queryArgs?.getString(ContentResolver.QUERY_ARG_SQL_SELECTION),
        queryArgs?.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS),
        queryArgs?.let(::sortOrder),
        limit?.let { if (offset > 0) "$it OFFSET $offset" else "$it" } ?: uri.getQueryParameter("limit"),
    )
}

private fun sortOrder(queryArgs: Bundle): String? {
    queryArgs.getString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER)?.let { return it }

    val columns = queryArgs.getStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS) ?: return null
    val descending = queryArgs.getInt(ContentResolver.QUERY_ARG_SORT_DIRECTION) == ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
    return columns.joinToString { if (descending) "$it DESC" else it }
}
