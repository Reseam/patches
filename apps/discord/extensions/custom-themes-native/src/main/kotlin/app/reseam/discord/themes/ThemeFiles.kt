// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ThemeFiles")

package app.reseam.discord.themes

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.reseam.bundle.writeAtomically
import app.reseam.runtime.Export
import java.io.File

private const val MIME_TYPE = "application/json"

// Discord's own FileProvider.getUriForFile, which the custom themes patch fills in.
@Export external fun uriForFile(context: Context, authority: String, file: File): Uri

internal fun Context.themeFile(name: String): File =
    File(filesDir, "reseam-patches/discord-themes/$name")

internal fun Activity.shareThemeFile(fileName: String, json: String, title: String?) {
    val directory = themeFile("shared")
    directory.listFiles()?.forEach { it.delete() }
    val file = File(directory, fileName)
    file.writeAtomically(json)
    val uri = uriForFile(this, "$packageName.file-provider", file)
    val send =
        Intent(Intent.ACTION_SEND)
            .setType(MIME_TYPE)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .apply { clipData = ClipData.newRawUri(fileName, uri) }
    runOnUiThread { startActivity(Intent.createChooser(send, title)) }
}
