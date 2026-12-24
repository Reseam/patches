// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ThemeActions")

package app.reseam.discord.themes

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import app.reseam.bundle.Logger
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.showToast
import app.reseam.discord.settings.DiscordStrings
import app.reseam.runtime.Export
import app.reseam.runtime.Reseam
import kotlin.concurrent.thread

private const val PHOENIX_ACTIVITY = "com.discord.nativeapp.MainActivity"
private val THEME_FILE_TYPES = listOf("application/json", "text/plain", "application/octet-stream")

// The RN client reads the theme library when it starts.
private const val RESTART = "Restart Discord to see the theme"

/** Whether [context] shows over Phoenix. The RN client has theme screens of its own, which keep the library in memory. */
@Export
fun isPhoenix(context: Context): Boolean =
    generateSequence(context) { (it as? ContextWrapper)?.baseContext }.any { it.javaClass.name == PHOENIX_ACTIVITY }

@Export
fun openThemes(activity: Activity) {
    val library = try {
        ThemeLibrary(activity)
    } catch (error: Exception) {
        Logger.warn(error) { "discord themes: cannot read the saved themes" }
        ReseamPatches.bundle().ui(activity).dialog()
            .title(DiscordStrings.themes)
            .message(DiscordStrings.themesUnreadable)
            .dismissAction(DiscordStrings.themeClose)
            .show()
        return
    }
    ThemesScreen(activity, library).show()
}

@Export
fun importTheme(activity: Activity) = pickTheme(activity) { document ->
    ThemeLibrary(activity).run { apply(add(document).id) }
    activity.showToast("${document.name} imported. $RESTART")
}

@Export
fun chooseTheme(activity: Activity) {
    val library = ThemeLibrary(activity)
    val choices = listOf(null to "Discord's own") + library.themes.map { it.id to it.document.name }
    AlertDialog.Builder(activity)
        .setTitle("Theme")
        .setSingleChoiceItems(choices.map { it.second }.toTypedArray(), choices.indexOfFirst { it.first == library.applied }) { dialog, which ->
            library.apply(choices[which].first)
            dialog.dismiss()
            Toast.makeText(activity, RESTART, Toast.LENGTH_LONG).show()
        }
        .show()
}

internal fun pickTheme(activity: Activity, onPicked: (ThemeDocument) -> Unit) =
    Reseam.openFile(activity, THEME_FILE_TYPES) { uri ->
        thread(name = "Reseam-ThemeImport") {
            val theme = runCatching { ThemeDocument.parse(activity.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }) }
            activity.runOnUiThread {
                theme.fold(onPicked) { error ->
                    Logger.warn(error) { "discord themes: cannot import a file" }
                    activity.showToast(DiscordStrings.themeImportFailed)
                }
            }
        }
    }
