// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.series

import org.json.JSONArray
import org.json.JSONObject

private const val ID = "id"
private const val TITLE = "title"
private const val EPISODES = "episodes"
private const val WATCHED = "watched"
private const val PLAYING = "playing"
private const val SECONDS = "seconds"
private const val LENGTH = "length"

internal data class Episode(val id: String, val title: String)

internal data class Position(val episodeId: String, val seconds: Long, val length: Long)

internal data class Series(
    val id: String,
    val title: String,
    val episodes: List<Episode>,
    val watched: Set<String> = emptySet(),
    val playing: Position? = null,
) {
    /** The episode left partway, or else the one after the last one watched. */
    val next: Episode?
        get() =
            episodes.firstOrNull { it.id == playing?.episodeId }
                ?: episodes.drop(episodes.indexOfLast { it.id in watched } + 1).firstOrNull()
                ?: episodes.firstOrNull { it.id !in watched }

    fun number(episode: Episode): Int = episodes.indexOf(episode) + 1

    fun at(position: Position): Series =
        if (position.isFinished) finish(position.episodeId) else copy(playing = position)

    fun finish(episodeId: String): Series = copy(watched = watched + episodeId, playing = playing?.takeIf { it.episodeId != episodeId })

    fun toJson(): JSONObject =
        JSONObject()
            .put(ID, id)
            .put(TITLE, title)
            .put(EPISODES, JSONArray(episodes.map { JSONObject().put(ID, it.id).put(TITLE, it.title) }))

    fun progressJson(): JSONObject =
        JSONObject()
            .put(WATCHED, JSONArray(watched))
            .put(PLAYING, playing?.let { JSONObject().put(ID, it.episodeId).put(SECONDS, it.seconds).put(LENGTH, it.length) })

    fun withProgress(json: JSONObject): Series =
        copy(
            watched = json.getJSONArray(WATCHED).run { List(length(), ::getString) }.toSet(),
            playing = json.optJSONObject(PLAYING)?.run { Position(getString(ID), getLong(SECONDS), getLong(LENGTH)) },
        )

    companion object {
        fun of(json: JSONObject): Series =
            Series(
                json.getString(ID),
                json.getString(TITLE),
                json.getJSONArray(EPISODES).run { List(length()) { getJSONObject(it).run { Episode(getString(ID), getString(TITLE)) } } },
            )
    }
}

// Credits and end screens are not watched to the end.
private val Position.isFinished: Boolean
    get() = length > 0 && seconds >= length * 9 / 10
