// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import android.content.Context
import app.reseam.bundle.Logger
import app.reseam.bundle.readAtomically
import app.reseam.bundle.writeAtomically
import org.json.JSONArray
import org.json.JSONObject

private const val LIBRARY_VERSION = 1

internal class LibraryTheme(val id: String, val revision: Int, val document: ThemeDocument) {
    val builtIn get() = id == RESEAM_THEME_ID
}

/**
 * The theme library both clients share, in the format the RN store writes. Every change also
 * writes the applied theme's document to `applied.json`, which Phoenix reads when it starts.
 * Fails when the saved library can't be read, so nothing writes over it.
 */
internal class ThemeLibrary(private val context: Context) {
    private val file = context.themeFile("themes.json")
    private val saved = file.readAtomically().takeIf(String::isNotEmpty)?.let(::JSONObject)
        ?: JSONObject().put("version", LIBRARY_VERSION).put("themes", JSONArray()).put("backgroundStyles", JSONObject())
    private val builtIn = LibraryTheme(RESEAM_THEME_ID, 1, ThemeDocument.parse(RESEAM_THEME))
    private var own = saved.getJSONArray("themes").objects().map { LibraryTheme(it.getString("id"), it.getInt("revision"), ThemeDocument.of(it.getJSONObject("theme"))) }

    init {
        check(saved.getInt("version") == LIBRARY_VERSION) { "Theme library version ${saved.getInt("version")} is not supported" }
    }

    val themes: List<LibraryTheme> get() = listOf(builtIn) + own

    /** Null while Discord's own theme shows. */
    var applied: String? = if (saved.isNull("applied")) null else saved.getString("applied")
        private set

    fun add(document: ThemeDocument): LibraryTheme {
        val theme = LibraryTheme("${System.currentTimeMillis().toString(36)}${(0..9999).random()}", 1, document)
        own += theme
        save()
        return theme
    }

    fun update(theme: LibraryTheme, document: ThemeDocument): LibraryTheme {
        val updated = LibraryTheme(theme.id, theme.revision + 1, document)
        own = own.map { if (it.id == theme.id) updated else it }
        save()
        if (applied == theme.id) AppliedTheme.changed(document)
        return updated
    }

    fun delete(theme: LibraryTheme) {
        own = own.filterNot { it.id == theme.id }
        saved.getJSONObject("backgroundStyles").remove(theme.id)
        if (applied == theme.id) apply(null) else save()
    }

    fun apply(id: String?) {
        applied = id
        save()
        AppliedTheme.changed(appliedDocument)
    }

    val appliedDocument get() = themes.find { it.id == applied }?.document

    private fun save() {
        saved.put("themes", JSONArray(own.map { JSONObject().put("id", it.id).put("revision", it.revision).put("theme", it.document.json) }))
            .put("applied", applied ?: JSONObject.NULL)
        file.writeAtomically(saved.toString())
        writeApplied(context, appliedDocument?.json?.toString())
    }
}

/** The theme Phoenix shows, which its theme screens change while it runs. */
object AppliedTheme {
    @Volatile private var follower: ((ThemeDocument?) -> Unit)? = null

    /** Gives [show] the saved theme, then each one the theme screens apply; null is Discord's own. */
    fun follow(context: Context, show: (ThemeDocument?) -> Unit) {
        follower = show
        show(saved(context))
    }

    // Phoenix asks while Discord starts, so a theme that can't be read must not stop it.
    private fun saved(context: Context) =
        try {
            context.themeFile("applied.json").readAtomically().takeIf(String::isNotEmpty)?.let(ThemeDocument::parse)
        } catch (error: Exception) {
            Logger.warn(error) { "discord themes: cannot read the applied theme" }
            null
        }

    internal fun changed(theme: ThemeDocument?) = follower?.invoke(theme)
}

internal fun writeApplied(context: Context, document: String?) {
    val file = context.themeFile("applied.json")
    if (document == null) file.delete() else file.writeAtomically(document)
}

private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
