// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ReelDownloads")

package app.reseam.facebook.download

import android.content.Context
import android.net.Uri
import app.reseam.bundle.saveInBackground
import app.reseam.facebook.settings.DownloadSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.runtime.Export

/** A tap on Download; the patch gives it the sheet's click type, whose method calls [download]. */
@Export
class ReelTap(val context: Context, val reel: Any, val origin: Any)

/** A row in Facebook's own model. */
@Export
external fun newRow(title: String, tap: ReelTap): Any

/** Adds [row] to the rows of the grouped sheet. */
@Export
external fun addGrouped(row: Any, rows: List<Any?>)

@Export
external fun idOf(reel: Any): String?

/** What the player that shows [reel] at [origin] plays, or null while it has nothing loaded. */
@Export
external fun sourceOf(reel: Any, origin: Any): Any?

@Export
external fun hdUrlOf(source: Any): Uri?

@Export
external fun urlOf(source: Any): Uri?

@Export
external fun manifestOf(source: Any): String?

/** Adds Download to a reel's sheet, which is built as [rows] or [groupedRows]. */
@Export
fun addRow(rows: MutableList<Any?>?, groupedRows: List<Any?>?, context: Context, reel: Any, origin: Any?) {
    if (!DownloadSettings.downloadVideos.value || origin == null) return
    val row = newRow(FacebookStrings.download, ReelTap(context, reel, origin))
    rows?.add(row)
    groupedRows?.let { addGrouped(row, it) }
}

@Export
fun download(tap: ReelTap) {
    val video = sourceOf(tap.reel, tap.origin)?.let { source ->
        videoDownload(idOf(tap.reel), listOf(hdUrlOf(source)?.toString(), urlOf(source)?.toString()), manifestOf(source))
    }
    tap.context.saveInBackground { listOfNotNull(video) }
}
