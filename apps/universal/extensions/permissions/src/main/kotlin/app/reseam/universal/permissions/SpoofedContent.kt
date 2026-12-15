// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedContent")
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
import android.content.ContentProviderClient
import android.content.ContentProviderOperation
import android.content.ContentProviderResult
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.database.ContentObserver
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.RemoteException
import android.provider.CallLog
import android.provider.ContactsContract
import app.reseam.runtime.Export
import java.io.FileNotFoundException
import java.io.InputStream

/** Stand-in contacts, one `name=number` per line, filled in while patching. */
@Export external fun dummyContacts(): String

/** Stand-in calls, one `name=number` or `number` per line, filled in while patching. */
@Export external fun dummyCalls(): String

private const val WRITE_SMS = "android.permission.WRITE_SMS"
private const val CONTACTS = ContactsContract.AUTHORITY
private const val CALL_LOG = CallLog.AUTHORITY

/** The permissions that let an app read and write a provider. */
private class Guard(val read: String, val write: String)

private val GUARDS = mapOf(
    CONTACTS to Guard(READ_CONTACTS, WRITE_CONTACTS),
    "contacts" to Guard(READ_CONTACTS, WRITE_CONTACTS),
    CALL_LOG to Guard(READ_CALL_LOG, WRITE_CALL_LOG),
    "call_log_shadow" to Guard(READ_CALL_LOG, WRITE_CALL_LOG),
    "sms" to Guard(READ_SMS, WRITE_SMS),
    "mms" to Guard(READ_SMS, WRITE_SMS),
    "mms-sms" to Guard(READ_SMS, WRITE_SMS),
    "com.android.calendar" to Guard(READ_CALENDAR, WRITE_CALENDAR),
    "com.android.voicemail" to Guard(READ_VOICEMAIL, ADD_VOICEMAIL),
)

private fun readsStandIn(authority: String?) = GUARDS[authority]?.let { usesStandIn(it.read) } == true

private fun writesStandIn(authority: String?) = GUARDS[authority]?.let { usesStandIn(it.write) } == true

/** Runs a write, and fakes its success when Android refuses a provider the app was told it may read or write. */
private inline fun <T> write(authority: String?, standIn: () -> T, real: () -> T): T {
    if (writesStandIn(authority)) return standIn()
    return try {
        real()
    } catch (refused: SecurityException) {
        val guard = GUARDS[authority] ?: throw refused
        if (!isSpoofed(guard.read) && !isSpoofed(guard.write)) throw refused
        standIn()
    }
}

@Export
fun query(resolver: ContentResolver, uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? =
    standIn(uri, projection, selection, selectionArgs) ?: resolver.query(uri, projection, selection, selectionArgs, sortOrder)

@Export(name = "queryCancellable")
fun query(resolver: ContentResolver, uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?, signal: CancellationSignal?): Cursor? =
    standIn(uri, projection, selection, selectionArgs) ?: resolver.query(uri, projection, selection, selectionArgs, sortOrder, signal)

@Export(name = "queryWithArgs")
fun query(resolver: ContentResolver, uri: Uri, projection: Array<String>?, queryArgs: Bundle?, signal: CancellationSignal?): Cursor? =
    standIn(uri, projection, queryArgs?.getString(ContentResolver.QUERY_ARG_SQL_SELECTION), queryArgs?.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS))
        ?: resolver.query(uri, projection, queryArgs, signal)

@Export(name = "queryClient")
@Throws(RemoteException::class)
fun query(client: ContentProviderClient, uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? =
    standIn(uri, projection, selection, selectionArgs) ?: client.query(uri, projection, selection, selectionArgs, sortOrder)

@Export(name = "queryClientCancellable")
@Throws(RemoteException::class)
fun query(client: ContentProviderClient, uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?, signal: CancellationSignal?): Cursor? =
    standIn(uri, projection, selection, selectionArgs) ?: client.query(uri, projection, selection, selectionArgs, sortOrder, signal)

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
    write(authority, {
        operations.map { if (it.isInsert) ContentProviderResult(ContentUris.withAppendedId(it.uri, 0)) else ContentProviderResult(0) }.toTypedArray()
    }) { resolver.applyBatch(authority, operations) }

/** The stand-in data never changes, so the app gets no observer for it. */
@Export
fun registerContentObserver(resolver: ContentResolver, uri: Uri, notifyForDescendants: Boolean, observer: ContentObserver) {
    if (!readsStandIn(uri.authority)) resolver.registerContentObserver(uri, notifyForDescendants, observer)
}

@Export
@Throws(FileNotFoundException::class)
fun openInputStream(resolver: ContentResolver, uri: Uri): InputStream? {
    if (readsStandIn(uri.authority)) throw FileNotFoundException("No content for $uri")
    return resolver.openInputStream(uri)
}

/** What a query of a spoofed provider returns, or null to query the provider. */
private fun standIn(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?): Cursor? {
    if (!readsStandIn(uri.authority)) return null

    val rows = when (uri.authority) {
        CONTACTS, "contacts" -> contactRows(uri, selection, selectionArgs)
        CALL_LOG, "call_log_shadow" -> callRows(uri)
        else -> emptyList()
    }
    val columns = projection ?: rows.firstOrNull()?.keys?.toTypedArray() ?: arrayOf("_id")

    return MatrixCursor(columns, rows.size).apply {
        rows.forEach { row -> addRow(columns.map { row[it] }) }
    }
}

private class Entry(val id: Long, val name: String?, val number: String) {
    val normalized = number.filterIndexed { index, char -> char.isDigit() || char == '+' && index == 0 }
}

private fun entries(text: String): List<Entry> =
    text.lines().map(String::trim).filter(String::isNotEmpty).mapIndexed { index, line ->
        val name = line.substringBeforeLast('=', "").trim().takeIf { '=' in line && it.isNotEmpty() }
        Entry(index + 1L, name, line.substringAfterLast('=').trim())
    }

private val contacts by lazy { entries(dummyContacts()).map { if (it.name == null) Entry(it.id, it.number, it.number) else it } }
private val calls by lazy { entries(dummyCalls()) }

/** Tables of the contacts provider that list people or their phone numbers; the stand-in contacts have nothing else. */
private val CONTACT_TABLES = setOf("contacts", "raw_contacts", "data", "phone_lookup", "phone_lookup_enterprise", "entities")
private val NON_PHONE_DATA = setOf("emails", "postals", "groups")

private fun contactRows(uri: Uri, selection: String?, selectionArgs: Array<String>?): List<Map<String, Any?>> {
    val segments = uri.pathSegments
    if (segments.firstOrNull() !in CONTACT_TABLES || segments.getOrNull(1) in NON_PHONE_DATA) return emptyList()

    val filter = when {
        segments.firstOrNull()?.startsWith("phone_lookup") == true -> segments.getOrNull(1)
        segments.contains("filter") -> segments.getOrNull(segments.indexOf("filter") + 1)
        else -> null
    }

    val id = segments.getOrNull(1)?.toLongOrNull()
    val mimeType = ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE

    val asksOtherKind = selection.orEmpty().contains("mimetype") &&
        mimeType !in selection.orEmpty() && selectionArgs.orEmpty().none { it == mimeType }
    if (asksOtherKind) return emptyList()

    return contacts
        .filter { id == null || it.id == id }
        .filter { filter == null || it.matches(filter) }
        .map(::contactRow)
}

private fun Entry.matches(query: String): Boolean {
    val digits = query.filter(Char::isDigit)
    return digits.isNotEmpty() && normalized.endsWith(digits.takeLast(7)) || name.orEmpty().contains(query, ignoreCase = true)
}

/** A contact as each table of the contacts provider names its columns. */
private fun contactRow(entry: Entry): Map<String, Any?> = mapOf(
    "_id" to entry.id,
    "contact_id" to entry.id,
    "raw_contact_id" to entry.id,
    "name_raw_contact_id" to entry.id,
    "lookup" to "reseam${entry.id}",
    "display_name" to entry.name,
    "display_name_alt" to entry.name,
    "sort_key" to entry.name,
    "sort_key_alt" to entry.name,
    "display_name_source" to ContactsContract.DisplayNameSources.STRUCTURED_NAME,
    "has_phone_number" to 1,
    "in_visible_group" to 1,
    "in_default_directory" to 1,
    "starred" to 0,
    "times_contacted" to 0,
    "last_time_contacted" to 0,
    "mimetype" to ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
    "data1" to entry.number,
    "number" to entry.number,
    "data4" to entry.normalized,
    "normalized_number" to entry.normalized,
    "data2" to ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE,
    "type" to ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE,
    "is_primary" to 0,
    "is_super_primary" to 0,
    "deleted" to 0,
    "version" to 1,
)

/** Incoming calls an hour apart, as the call log names their columns. */
private fun callRows(uri: Uri): List<Map<String, Any?>> {
    val id = uri.pathSegments.getOrNull(1)?.toLongOrNull()
    val now = System.currentTimeMillis()

    return calls.filter { id == null || it.id == id }.map { call ->
        val date = now - call.id * 3_600_000
        mapOf(
            "_id" to call.id,
            "number" to call.number,
            "name" to call.name,
            "numbertype" to ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE,
            "normalized_number" to call.normalized,
            "formatted_number" to call.number,
            "type" to CallLog.Calls.INCOMING_TYPE,
            "date" to date,
            "duration" to 60,
            "new" to 0,
            "is_read" to 1,
            "presentation" to CallLog.Calls.PRESENTATION_ALLOWED,
            "features" to 0,
            "last_modified" to date,
        )
    }
}
