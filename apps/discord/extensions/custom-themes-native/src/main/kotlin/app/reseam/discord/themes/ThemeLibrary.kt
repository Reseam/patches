// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import android.content.Context
import app.reseam.bundle.readAtomically
import app.reseam.bundle.writeAtomically
import org.json.JSONArray
import org.json.JSONObject

private const val THEME_FORMAT = "reseam.discord-theme"
private const val THEME_VERSION = 1
private const val LIBRARY_VERSION = 1

/** A theme in the library, its document as the theme file holds it. */
internal class LibraryTheme(val id: String, val revision: Int, val document: JSONObject) {
    val name: String get() = document.getString("name")
}

/**
 * The theme library both clients share, in the format the RN store writes. Every change also
 * writes the applied theme's document to `applied.json`, which is all Phoenix reads.
 */
internal class ThemeLibrary(private val context: Context) {
    private val file = context.themeFile("themes.json")
    private val saved = file.readAtomically().takeIf(String::isNotEmpty)?.let(::JSONObject)
    private val library = saved?.getJSONArray("themes")?.objects()?.map { LibraryTheme(it.getString("id"), it.getInt("revision"), it.getJSONObject("theme")) }.orEmpty()
    private val builtIn = LibraryTheme(RESEAM_THEME_ID, 1, JSONObject(RESEAM_THEME))

    val themes: List<LibraryTheme> = listOf(builtIn) + library

    val applied: String? = saved?.optString("applied")?.takeIf { saved.opt("applied") != JSONObject.NULL && it.isNotEmpty() }

    // Adds the theme file [json] holds and applies it; throws when it is not a Reseam theme file.
    fun import(json: String): LibraryTheme {
        val document = JSONObject(json)
        check(document.optString("format") == THEME_FORMAT && document.optInt("version") == THEME_VERSION && document.optString("name").isNotEmpty()) {
            "Not a Reseam theme file"
        }
        val theme = LibraryTheme("${System.currentTimeMillis().toString(36)}${(0..9999).random()}", 1, document)
        save(library + theme, theme.id)
        return theme
    }

    fun apply(id: String?) = save(library, id)

    private fun save(library: List<LibraryTheme>, applied: String?) {
        val document = JSONObject()
            .put("version", LIBRARY_VERSION)
            .put("themes", JSONArray(library.map { JSONObject().put("id", it.id).put("revision", it.revision).put("theme", it.document) }))
            .put("applied", applied ?: JSONObject.NULL)
            .put("backgroundStyles", saved?.optJSONObject("backgroundStyles") ?: JSONObject())
        file.writeAtomically(document.toString())
        writeApplied(context, (listOf(builtIn) + library).firstOrNull { it.id == applied }?.document?.toString())
    }
}

internal fun writeApplied(context: Context, document: String?) {
    val file = context.themeFile("applied.json")
    if (document == null) file.delete() else file.writeAtomically(document)
}

private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
