// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

import org.json.JSONObject
import org.json.JSONTokener

private const val MUSIC_CLIENT = """{"client":{"clientName":"ANDROID_MUSIC","clientVersion":"9.51.51"}}"""
private const val MUSIC_WEB_CLIENT = """{"client":{"clientName":"WEB_REMIX","clientVersion":"1.20261210.01.00","hl":"en"}}"""
private const val ARTIST_LISTS =
    "contents.singleColumnBrowseResultsRenderer.tabs.tabRenderer.content.sectionListRenderer.contents(musicShelfRenderer.title,musicCarouselShelfRenderer.header.musicCarouselShelfBasicHeaderRenderer.title)"
private const val ARTIST_TRACKS =
    "contents.twoColumnBrowseResultsRenderer.secondaryContents.sectionListRenderer.contents.musicPlaylistShelfRenderer.contents.musicResponsiveListItemRenderer(playlistItemData,thumbnail.musicThumbnailRenderer.thumbnail.thumbnails.url,flexColumns.musicResponsiveListItemFlexColumnRenderer.text)"
private const val LYRIC_LINES =
    "content.engagementPanelSectionListRenderer.content.elementRenderer.newElement.type.componentType.model.timedLyricsModel.lyricsData.timedLyricsData.lyricLine"
private val PICTURE_SIZE = Regex("""=w\d+-h\d+""")
private val LYRIC_LINE = Regex(""""lyricLine":("(?:[^"\\]|\\.)*")""")

/** Ends the name of the channels YouTube makes for artists, whose videos are songs that show their cover the whole time. */
const val SONG_CHANNEL = " - Topic"

object MusicCatalog {
    const val COVER_SIZE = 544

    class Song(val title: String, val artist: String, val seconds: Long)

    /** Blocks until it arrives. */
    fun song(videoId: String): Song? = InnerTube.readOrNull {
        InnerTube.request("player", "videoDetails(title,author,lengthSeconds)", JSONObject().put("videoId", videoId)).optJSONObject("videoDetails")?.let {
            Song(it.getString("title"), it.getString("author").removeSuffix(SONG_CHANNEL), it.getString("lengthSeconds").toLong())
        }
    }

    /** The lines of YouTube Music's lyrics panel [panel] with [params]. Blocks until they arrive. */
    fun lyricLines(panel: String, params: String): List<String>? = InnerTube.readOrNull {
        val answer = InnerTube.request("get_panel", LYRIC_LINES, JSONObject().put("panelId", panel).put("params", params), MUSIC_CLIENT)
        LYRIC_LINE.findAll(answer.toString()).map { JSONTokener(it.groupValues[1]).nextValue() as String }.toList().ifEmpty { null }
    }

    /** The [cover] is square, [COVER_SIZE] pixels wide. */
    class Track(val id: String, val title: String, val length: String, val cover: String)

    /** A list on an artist's page in YouTube Music, by its English title. */
    enum class ArtistList(internal val title: String) {
        SONGS("Top songs"),
        VIDEOS("Videos"),
    }

    /** The first page of an artist's songs or music videos, the most popular first. Blocks until they arrive. */
    fun artistTracks(channelId: String, list: ArtistList): List<Track>? = InnerTube.readOrNull {
        val titles = InnerTube.request("browse", ARTIST_LISTS, JSONObject().put("browseId", channelId), MUSIC_WEB_CLIENT).objectsNamed("title")
        val playlist = titles.find { textOf(it) == list.title }?.let { it.objectsNamed("browseEndpoint").firstOrNull() } ?: return@readOrNull emptyList()
        val page = InnerTube.request("browse", ARTIST_TRACKS, JSONObject().put("browseId", playlist.getString("browseId")), MUSIC_WEB_CLIENT)
        page.objectsNamed("musicResponsiveListItemRenderer").filter { it.has("playlistItemData") }.map {
            val columns = it.objectsNamed("text")
            Track(it.getJSONObject("playlistItemData").getString("videoId"), textOf(columns.first()), textOf(columns.last()), coverOf(it))
        }
    }

    private fun coverOf(track: JSONObject): String {
        val pictures = track.getJSONObject("thumbnail").getJSONObject("musicThumbnailRenderer").getJSONObject("thumbnail").getJSONArray("thumbnails")
        return pictures.getJSONObject(0).getString("url").replace(PICTURE_SIZE, "=w$COVER_SIZE-h$COVER_SIZE")
    }

    private fun textOf(text: JSONObject): String = text.getJSONArray("runs").getJSONObject(0).getString("text")
}
