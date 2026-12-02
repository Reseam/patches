// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri

private const val VIDEO = "video:"
private const val PLAYLIST = "playlist:"
private const val FAILED = "failed:"
private const val SAVED_SONG = "song:"
private const val FILE = "file:"

/** Downloads made only to be saved, and the files being written, kept until each is done so a restart can finish them. */
internal class PendingSaves(context: Context) {
    private val preferences = context.getSharedPreferences("reseam_pending_saves", Context.MODE_PRIVATE)

    private val SaveTarget.key: String
        get() =
            when (this) {
                is SaveTarget.Video -> VIDEO + id
                is SaveTarget.Playlist -> PLAYLIST + id
            }

    private val SaveTarget.Playlist.songs: String
        get() = "$SAVED_SONG$id/"

    /** What waits for its download. */
    val waiting: List<SaveTarget>
        get() = targets(saved = false)

    /** What is saved, and is still to be removed from the app. */
    val saved: List<SaveTarget>
        get() = targets(saved = true)

    /** Files a save has not finished writing. */
    val files: List<Uri>
        get() = keys(FILE).map(Uri::parse)

    private fun targets(saved: Boolean): List<SaveTarget> =
        keys(VIDEO) { it == saved }.map(SaveTarget::Video) + keys(PLAYLIST) { it == saved }.map(SaveTarget::Playlist)

    private fun keys(prefix: String, matches: (Any?) -> Boolean = { true }): List<String> =
        preferences.all.filter { (key, value) -> key.startsWith(prefix) && matches(value) }.keys.map { it.removePrefix(prefix) }

    operator fun contains(target: SaveTarget): Boolean = preferences.contains(target.key)

    fun add(target: SaveTarget) = preferences.edit().putBoolean(target.key, false).apply()

    fun markSaved(target: SaveTarget) = preferences.edit().putBoolean(target.key, true).apply()

    fun remove(target: SaveTarget) {
        val edit = preferences.edit().remove(target.key)
        if (target is SaveTarget.Playlist) removeAll(edit, target.songs)
        if (waiting.none { it is SaveTarget.Playlist && it != target }) removeAll(edit, FAILED)
        edit.apply()
    }

    private fun removeAll(edit: SharedPreferences.Editor, prefix: String) = keys(prefix).forEach { edit.remove(prefix + it) }

    /** A song of a waiting playlist that will not download, which the playlist's save does not wait for. */
    fun addFailed(videoId: String) = preferences.edit().putBoolean(FAILED + videoId, true).apply()

    fun hasFailed(videoId: String): Boolean = preferences.contains(FAILED + videoId)

    /** A song of a waiting playlist that is saved, which a save that starts over skips. */
    fun addSavedSong(playlist: SaveTarget.Playlist, videoId: String) {
        if (playlist in this) preferences.edit().putBoolean(playlist.songs + videoId, true).apply()
    }

    fun hasSavedSong(playlist: SaveTarget.Playlist, videoId: String): Boolean =
        preferences.contains(playlist.songs + videoId)

    fun addFile(file: Uri) = preferences.edit().putBoolean(FILE + file, true).apply()

    fun removeFile(file: Uri) = preferences.edit().remove(FILE + file).apply()
}
