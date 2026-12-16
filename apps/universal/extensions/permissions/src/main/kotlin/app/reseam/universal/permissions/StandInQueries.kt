// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.universal.permissions

import android.database.Cursor
import android.database.DatabaseUtils
import android.database.MatrixCursor
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.util.Log

/** The stand-in rows a URI names: a table and a condition on it. A null table names nothing the stand-ins have. */
private class Scope(val table: String?, val where: String? = null)

private val NOTHING = Scope(null)

private fun scopeOf(uri: Uri): Scope {
    val path = uri.pathSegments
    val rest = path.drop(1)

    return when (uri.authority) {
        ContactsContract.AUTHORITY, "contacts" -> when (path.firstOrNull()) {
            "contacts", "raw_contacts", "entities", "raw_contact_entities", "people" -> rowScope(CONTACTS_TABLE, standInContacts, rest)
            "data", "phones" -> phoneScope(rest)
            "phone_lookup", "phone_lookup_enterprise" -> matching(CONTACTS_TABLE, standInContacts, rest.firstOrNull())
            else -> NOTHING
        }
        CallLog.AUTHORITY, "call_log_shadow" -> if (path.firstOrNull() == "calls") rowScope(CALLS_TABLE, standInCalls, rest) else NOTHING
        else -> NOTHING
    }
}

/** Parts of a row's path that still name that row's contact. */
private val ROW_PARTS = setOf(null, "data", "entities", "entity")

/** `table`, `table/#` and the row's data, `table/lookup/key[/#]` and `table/filter/query`. */
private fun rowScope(table: String, entries: List<Entry>, rest: List<String>): Scope = when (val first = rest.firstOrNull()) {
    null -> Scope(table)
    "filter" -> matching(table, entries, rest.getOrNull(1))
    "lookup" -> rest.getOrNull(2)?.toLongOrNull()?.let { byId(table, it) }
        ?: rest.getOrNull(1)?.let { Scope(table, "lookup = ${DatabaseUtils.sqlEscapeString(it)}") }
        ?: NOTHING
    else -> first.toLongOrNull()?.takeIf { rest.getOrNull(1) in ROW_PARTS }?.let { byId(table, it) } ?: NOTHING
}

private val PHONE_KINDS = setOf("phones", "callables", "contactables")

/** Data rows: the stand-ins only have phone numbers. */
private fun phoneScope(rest: List<String>): Scope {
    val first = rest.firstOrNull() ?: return Scope(CONTACTS_TABLE)
    if (first in PHONE_KINDS) return rowScope(CONTACTS_TABLE, standInContacts, rest.drop(1))
    return first.toLongOrNull()?.let { byId(CONTACTS_TABLE, it) } ?: NOTHING
}

private fun byId(table: String, id: Long) = Scope(table, "_id = $id")

private fun matching(table: String, entries: List<Entry>, query: String?): Scope {
    if (query.isNullOrEmpty()) return Scope(table)
    return Scope(table, "_id IN (${entries.filter { it.matches(query) }.joinToString { it.id.toString() }})")
}

/**
 * What a query of a spoofed provider returns: the stand-in rows [uri] names, filtered, ordered and limited as the
 * query asks. A query the stand-ins can't answer, such as one about a column they don't have, finds nothing.
 */
internal fun standInCursor(
    uri: Uri,
    projection: Array<String>?,
    selection: String?,
    selectionArgs: Array<String>?,
    sortOrder: String?,
    limit: String? = uri.getQueryParameter("limit"),
): Cursor {
    val scope = scopeOf(uri)
    val known = STAND_IN_COLUMNS[scope.table].orEmpty()
    val columns = projection ?: known.toTypedArray().ifEmpty { arrayOf("_id") }
    val table = scope.table ?: return MatrixCursor(columns)

    val where = listOfNotNull(scope.where, selection?.takeIf(String::isNotBlank)).joinToString(" AND ") { "($it)" }
    return try {
        val selected = columns.map { selectable(it, known) }.toTypedArray()
        standInDatabase.query(table, selected, where.ifEmpty { null }, selectionArgs, null, null, sortOrder, limit)
    } catch (unanswerable: SQLiteException) {
        Log.w("ReseamPermissions", "No stand-in rows for $uri", unanswerable)
        MatrixCursor(columns)
    }
}

/** A requested column: the stand-ins' own, or null for a column they don't have. Expressions stay as written. */
private fun selectable(column: String, known: Set<String>) = when {
    column in known -> column
    column.all { it.isLetterOrDigit() || it == '_' } -> "NULL AS $column"
    else -> column
}
