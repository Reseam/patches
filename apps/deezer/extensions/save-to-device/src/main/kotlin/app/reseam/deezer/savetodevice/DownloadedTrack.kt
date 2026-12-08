// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.deezer.savetodevice

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

internal class DownloadedTrack(val id: String, val file: File, val mediaId: String, encoding: String) {
    val isMp3 = encoding.startsWith("MP3")
    val mimeType = if (isMp3) "audio/mpeg" else "audio/flac"
    val extension = if (isMp3) "mp3" else "flac"
}

internal fun downloadedTracks(context: Context): List<DownloadedTrack> {
    val database = context.getDatabasePath("mediaprovider.db").takeIf { it.exists() } ?: return emptyList()
    return SQLiteDatabase.openDatabase(database.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
        db.rawQuery(
            "SELECT playableId, path, mediaId, encoding FROM LocalMediaIndexer " +
                "WHERE playableType = 'TRACK' AND state = 'DOWNLOADED' AND cipher = 'BF_CBC_STRIPE'",
            null,
        ).use { rows ->
            generateSequence { rows.takeIf { it.moveToNext() } }
                .map { DownloadedTrack(it.getString(0), File(it.getString(1)), it.getString(2), it.getString(3)) }
                .toList()
        }
    }
}
