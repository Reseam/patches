// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.nothingx.watch

import android.content.Context
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import java.security.MessageDigest

private const val DEVICES = "NtDeviceHistoryTable"

internal class WatchToken(val watch: String, val k1: String)

private class PairedDevice(val name: String, val address: String)

/** The K1 token of every paired watch that has connected. Other devices have none. */
internal fun watchTokens(context: Context): List<WatchToken> {
    val storage = SecureStorage(context)
    return pairedDevices(context).mapNotNull { device ->
        storage.read(md5(device.address))?.ifEmpty { null }?.let { WatchToken(device.name, it) }
    }
}

private fun pairedDevices(context: Context): List<PairedDevice> {
    val file = context.getDatabasePath("nothing_x.db").takeIf { it.exists() } ?: return emptyList()
    return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { database ->
        val created = DatabaseUtils.queryNumEntries(database, "sqlite_master", "type = 'table' AND name = ?", arrayOf(DEVICES)) > 0
        if (!created) return@use emptyList()
        database.rawQuery("SELECT coalesce(nullif(aliasName, ''), name, realMac), realMac FROM $DEVICES WHERE realMac IS NOT NULL", null).use { rows ->
            generateSequence { rows.takeIf { it.moveToNext() } }.map { PairedDevice(it.getString(0), it.getString(1)) }.toList()
        }
    }
}

private fun md5(text: String): String =
    MessageDigest.getInstance("MD5").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
