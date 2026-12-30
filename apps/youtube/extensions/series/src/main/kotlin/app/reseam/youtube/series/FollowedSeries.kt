// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.series

import android.content.Context
import app.reseam.runtime.Export
import app.reseam.youtube.core.ActiveAccount
import app.reseam.youtube.core.PublicPlaylists
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.playback.PlayingVideo
import app.reseam.youtube.settings.VideoSettings
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

private const val SERIES = "series"
private const val SAVE_EVERY_SECONDS = 5L

object FollowedSeries {
    private val series by lazy { preferences("reseam_series") }
    // Apart from the episodes, because it is written every few seconds while one plays.
    private val progress by lazy { preferences("reseam_series_progress") }
    private val storage = Executors.newSingleThreadExecutor { Thread(it, "Reseam-Series").apply { isDaemon = true } }
    private var followed: List<Series>? = null
    private var saved = Position("", 0, 0)

    internal val all: List<Series>
        @Synchronized
        get() = followed ?: JSONArray(series.getString(SERIES, "[]")).run { List(length()) { stored(getJSONObject(it)) } }.also { followed = it }

    internal fun find(playlistId: String): Series? = all.firstOrNull { it.id == playlistId }

    /** Blocks until the episodes arrive; false when they cannot be read. */
    internal fun follow(playlistId: String): Boolean {
        val playlist = PublicPlaylists.playlist(playlistId) ?: return false
        change { known -> if (known.any { it.id == playlistId }) known else listOf(Series(playlistId, playlist.title, episodesOf(playlist))) + known }
        return true
    }

    /** Reads the episodes of every series again. Blocks until they arrive. */
    internal fun refresh() {
        val playlists = all.associate { it.id to PublicPlaylists.playlist(it.id) }
        change { known -> known.map { one -> playlists[one.id]?.let { one.copy(title = it.title, episodes = episodesOf(it)) } ?: one } }
    }

    internal fun remove(playlistId: String) {
        change { known -> known.filterNot { it.id == playlistId } }
        progress.edit().remove(playlistId).apply()
    }

    /** Changes how far a series was watched. */
    internal fun edit(playlistId: String, change: (Series) -> Series) = watch { if (it.id == playlistId) change(it) else it }

    @Export
    @JvmStatic
    fun track() {
        if (VideoSettings.seriesTracker.value) PlayingVideo.observe(::saveProgress)
    }

    private fun saveProgress() {
        val time = PlayingVideo.report?.time ?: return
        val position = Position(PlayingVideo.videoId, time / 1000, PlayingVideo.length / 1000)
        if (position.episodeId == saved.episodeId && position.seconds in saved.seconds until saved.seconds + SAVE_EVERY_SECONDS) return
        saved = position
        if (ActiveAccount.isIncognito) return
        watch { one -> if (one.episodes.any { it.id == position.episodeId }) one.at(position) else one }
    }

    @Synchronized
    private fun change(edit: (List<Series>) -> List<Series>) {
        val changed = edit(all)
        followed = changed
        storage.execute { series.edit().putString(SERIES, JSONArray(changed.map { it.toJson() }).toString()).apply() }
    }

    @Synchronized
    private fun watch(edit: (Series) -> Series) {
        val before = all
        val after = before.map(edit)
        followed = after
        val changed = after.filterIndexed { index, one -> one !== before[index] }
        progress.edit().apply { changed.forEach { putString(it.id, it.progressJson().toString()) } }.apply()
    }

    private fun stored(json: JSONObject): Series = Series.of(json).let { one -> progress.getString(one.id, null)?.let { one.withProgress(JSONObject(it)) } ?: one }

    private fun episodesOf(playlist: PublicPlaylists.Playlist) = playlist.videos.map { Episode(it.id, it.title) }

    private fun preferences(name: String) = YouTubeContext.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)
}
