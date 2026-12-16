// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedLoaders")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.CursorLoader
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CallLog
import android.provider.ContactsContract
import app.reseam.runtime.Export
import java.io.InputStream

/** The URI a platform loader reads: a spoofed provider's goes to the stand-in provider. */
@Export
fun loaderUri(uri: Uri?): Uri? = uri?.let(::standInUri)

@Export
fun setUri(loader: CursorLoader, uri: Uri) = loader.setUri(standInUri(uri))

private fun calendarStandIn() = readsStandIn(CalendarContract.AUTHORITY)

/** The calendar has no stand-in events. */
private fun noEvents(projection: Array<String>?): Cursor = MatrixCursor(projection ?: arrayOf("_id"))

@Export
fun queryInstances(resolver: ContentResolver, projection: Array<String>, begin: Long, end: Long): Cursor? =
    if (calendarStandIn()) noEvents(projection) else CalendarContract.Instances.query(resolver, projection, begin, end)

@Export
fun queryInstancesMatching(resolver: ContentResolver, projection: Array<String>, begin: Long, end: Long, searchQuery: String): Cursor? =
    if (calendarStandIn()) noEvents(projection) else CalendarContract.Instances.query(resolver, projection, begin, end, searchQuery)

@Export
fun queryEventDays(resolver: ContentResolver, startDay: Int, numDays: Int, projection: Array<String>): Cursor? =
    if (calendarStandIn()) noEvents(projection) else CalendarContract.EventDays.query(resolver, startDay, numDays, projection)

@Export
fun queryReminders(resolver: ContentResolver, eventId: Long, projection: Array<String>): Cursor? =
    if (calendarStandIn()) noEvents(projection) else CalendarContract.Reminders.query(resolver, eventId, projection)

@Export
fun queryAttendees(resolver: ContentResolver, eventId: Long, projection: Array<String>): Cursor? =
    if (calendarStandIn()) noEvents(projection) else CalendarContract.Attendees.query(resolver, eventId, projection)

private fun contactsStandIn() = readsStandIn(ContactsContract.AUTHORITY)

/** Stand-in contacts have no photos. */
@Export
fun openContactPhotoInputStream(resolver: ContentResolver, contactUri: Uri): InputStream? =
    if (contactsStandIn()) null else ContactsContract.Contacts.openContactPhotoInputStream(resolver, contactUri)

@Export(name = "openContactPhotoInputStreamSized")
fun openContactPhotoInputStream(resolver: ContentResolver, contactUri: Uri, preferHighres: Boolean): InputStream? =
    if (contactsStandIn()) null else ContactsContract.Contacts.openContactPhotoInputStream(resolver, contactUri, preferHighres)

@Export
fun lookupContact(resolver: ContentResolver, lookupUri: Uri): Uri? {
    if (!contactsStandIn()) return ContactsContract.Contacts.lookupContact(resolver, lookupUri)

    return standInCursor(lookupUri, arrayOf("_id"), null, null, null).use { cursor ->
        if (cursor.moveToFirst()) ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, cursor.getLong(0)) else null
    }
}

/** The stand-in calls are all incoming. */
@Export
fun getLastOutgoingCall(context: Context): String =
    if (readsStandIn(CallLog.AUTHORITY)) "" else CallLog.Calls.getLastOutgoingCall(context)
