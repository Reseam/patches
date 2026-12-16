// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.universal.permissions

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.provider.CallLog
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.DisplayNameSources

/** A stand-in contact or call. Contacts, their raw contacts and their phone numbers share one id. */
internal class Entry(val id: Long, val name: String?, val number: String) {
    val normalized = number.filterIndexed { index, char -> char.isDigit() || char == '+' && index == 0 }

    /** How the contacts provider matches a name filter or a phone lookup: part of the name, or the same number. */
    fun matches(query: String): Boolean {
        val digits = query.filter(Char::isDigit)
        return digits.isNotEmpty() && normalized.endsWith(digits.takeLast(7)) || name.orEmpty().contains(query, ignoreCase = true)
    }
}

private fun entries(text: String): List<Entry> =
    text.lines().map(String::trim).filter(String::isNotEmpty).mapIndexed { index, line ->
        val name = line.substringBeforeLast('=', "").trim().takeIf { '=' in line && it.isNotEmpty() }
        Entry(index + 1L, name, line.substringAfterLast('=').trim())
    }

internal val standInContacts by lazy { entries(dummyContacts()).map { if (it.name == null) Entry(it.id, it.number, it.number) else it } }
internal val standInCalls by lazy { entries(dummyCalls()) }

internal const val CONTACTS_TABLE = "contacts"
internal const val CALLS_TABLE = "calls"

/** Each table's columns, with their SQLite types and values. One contacts row holds a contact and its phone number. */
private class Column(val type: String, val value: (Entry) -> Any?)

private const val INTEGER = "INTEGER"
private const val TEXT = "TEXT"

private val CONTACT_COLUMNS = linkedMapOf(
    "_id" to Column(INTEGER) { it.id },
    "contact_id" to Column(INTEGER) { it.id },
    "raw_contact_id" to Column(INTEGER) { it.id },
    "name_raw_contact_id" to Column(INTEGER) { it.id },
    "lookup" to Column(TEXT) { "reseam${it.id}" },
    "display_name" to Column(TEXT) { it.name },
    "display_name_alt" to Column(TEXT) { it.name },
    "sort_key" to Column(TEXT) { it.name },
    "sort_key_alt" to Column(TEXT) { it.name },
    "display_name_source" to Column(INTEGER) { DisplayNameSources.STRUCTURED_NAME },
    "has_phone_number" to Column(INTEGER) { 1 },
    "in_visible_group" to Column(INTEGER) { 1 },
    "in_default_directory" to Column(INTEGER) { 1 },
    "starred" to Column(INTEGER) { 0 },
    "times_contacted" to Column(INTEGER) { 0 },
    "last_time_contacted" to Column(INTEGER) { 0 },
    "contact_last_updated_timestamp" to Column(INTEGER) { standInTime() },
    "mimetype" to Column(TEXT) { Phone.CONTENT_ITEM_TYPE },
    "data1" to Column(TEXT) { it.number },
    "number" to Column(TEXT) { it.number },
    "data4" to Column(TEXT) { it.normalized },
    "normalized_number" to Column(TEXT) { it.normalized },
    "data2" to Column(INTEGER) { Phone.TYPE_MOBILE },
    "type" to Column(INTEGER) { Phone.TYPE_MOBILE },
    "is_primary" to Column(INTEGER) { 0 },
    "is_super_primary" to Column(INTEGER) { 0 },
    "deleted" to Column(INTEGER) { 0 },
    "version" to Column(INTEGER) { 1 },
)

/** Incoming calls an hour apart, before the time the app was patched, so they never move. */
private fun callDate(call: Entry) = standInTime() - call.id * 3_600_000

private val CALL_COLUMNS = linkedMapOf(
    "_id" to Column(INTEGER) { it.id },
    "number" to Column(TEXT) { it.number },
    "name" to Column(TEXT) { it.name },
    "numbertype" to Column(INTEGER) { Phone.TYPE_MOBILE },
    "normalized_number" to Column(TEXT) { it.normalized },
    "formatted_number" to Column(TEXT) { it.number },
    "type" to Column(INTEGER) { CallLog.Calls.INCOMING_TYPE },
    "date" to Column(INTEGER, ::callDate),
    "duration" to Column(INTEGER) { 60 },
    "new" to Column(INTEGER) { 0 },
    "is_read" to Column(INTEGER) { 1 },
    "presentation" to Column(INTEGER) { CallLog.Calls.PRESENTATION_ALLOWED },
    "features" to Column(INTEGER) { 0 },
    "last_modified" to Column(INTEGER, ::callDate),
)

internal val STAND_IN_COLUMNS: Map<String, Set<String>> = mapOf(CONTACTS_TABLE to CONTACT_COLUMNS.keys, CALLS_TABLE to CALL_COLUMNS.keys)

/** The stand-in entries as SQLite tables, so a query's own selection, order and limit apply to them as they would. */
internal val standInDatabase: SQLiteDatabase by lazy {
    SQLiteDatabase.create(null).apply {
        fill(CONTACTS_TABLE, CONTACT_COLUMNS, standInContacts)
        fill(CALLS_TABLE, CALL_COLUMNS, standInCalls)
    }
}

private fun SQLiteDatabase.fill(table: String, columns: Map<String, Column>, entries: List<Entry>) {
    execSQL("CREATE TABLE $table (${columns.entries.joinToString { (name, column) -> "$name ${column.type}" }})")

    for (entry in entries) {
        val values = ContentValues()
        for ((name, column) in columns) {
            when (val value = column.value(entry)) {
                is Long -> values.put(name, value)
                is Int -> values.put(name, value)
                else -> values.put(name, value as String?)
            }
        }
        insert(table, null, values)
    }
}
