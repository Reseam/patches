// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ThemeActions")

package app.reseam.discord.themes

import android.app.Activity
import android.app.AlertDialog
import android.app.Fragment
import android.content.Intent
import android.widget.Toast
import app.reseam.runtime.Export

private const val REQUEST_CODE = 0x7E3E
private const val TAG = "ReseamThemeImport"

// Both clients read the theme library when they start.
private const val RESTART = "Restart Discord to see the theme"

@Export
@Suppress("DEPRECATION")
fun importTheme(activity: Activity) {
    val request = ThemeFileRequest()
    activity.fragmentManager.beginTransaction().add(request, TAG).commitNow()
    request.startActivityForResult(
        Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
            .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/plain", "application/octet-stream")),
        REQUEST_CODE,
    )
}

@Export
fun chooseTheme(activity: Activity) {
    val library = ThemeLibrary(activity)
    val choices = listOf(null to "Discord's own") + library.themes.map { it.id to it.name }
    AlertDialog.Builder(activity)
        .setTitle("Theme")
        .setSingleChoiceItems(choices.map { it.second }.toTypedArray(), choices.indexOfFirst { it.first == library.applied }) { dialog, which ->
            library.apply(choices[which].first)
            dialog.dismiss()
            Toast.makeText(activity, RESTART, Toast.LENGTH_LONG).show()
        }
        .show()
}

/** A framework fragment receives the picked file without the host forwarding results. */
@Suppress("DEPRECATION")
class ThemeFileRequest : Fragment() {
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val activity = activity!!
        fragmentManager!!.beginTransaction().remove(this).commit()
        val uri = data?.data
        if (requestCode != REQUEST_CODE || resultCode != Activity.RESULT_OK || uri == null) return
        val message = runCatching {
            val json = activity.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
            "${ThemeLibrary(activity).import(json).name} imported. $RESTART"
        }.getOrElse { "This file is not a Reseam theme: ${it.message}" }
        Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
    }
}
