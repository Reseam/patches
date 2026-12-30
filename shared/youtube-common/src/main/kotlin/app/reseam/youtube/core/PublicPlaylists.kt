// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

import org.json.JSONObject

private const val PLAYLIST_ITEMS =
    "contents.twoColumnBrowseResultsRenderer.tabs.tabRenderer.content.sectionListRenderer.contents.itemSectionRenderer.contents"
private const val PLAYLIST_ITEM =
    "lockupViewModel(contentId,metadata.lockupMetadataViewModel.title.content),continuationItemViewModel.continuationCommand.innertubeCommand.continuationCommand"
private const val MAX_PLAYLIST_PAGES = 10
private val CONTINUATION = Regex(""""token":"([^"]+)"""")
private val CONTENT_ID = Regex(""""contentId":"([^"]+)"""")

/** Playlists that are not private. */
object PublicPlaylists {
    class Video(val id: String, val title: String)

    class Playlist(val title: String, val videos: List<Video>)

    /** The first page of a playlist's videos, in order. Blocks until they arrive. */
    fun videoIds(playlistId: String): List<String>? = InnerTube.readOrNull { videoIdsOf(playlistId) }

    /** Like [videoIds], but throws when they cannot be asked for. */
    fun videoIdsOf(playlistId: String): List<String>? {
        val page = InnerTube.request("browse", "$PLAYLIST_ITEMS.lockupViewModel.contentId", JSONObject().put("browseId", "VL$playlistId"))
        return CONTENT_ID.findAll(page.toString()).map { it.groupValues[1] }.toList().ifEmpty { null }
    }

    /** Up to [MAX_PLAYLIST_PAGES] pages of a playlist. Blocks until they arrive. */
    fun playlist(playlistId: String): Playlist? = InnerTube.readOrNull {
        val first = InnerTube.request("browse", "metadata.playlistMetadataRenderer.title,$PLAYLIST_ITEMS($PLAYLIST_ITEM)", JSONObject().put("browseId", "VL$playlistId"))
        val title = first.optJSONObject("metadata")?.optJSONObject("playlistMetadataRenderer")?.optString("title") ?: return@readOrNull null
        val pages = generateSequence(first) { page ->
            CONTINUATION.find(page.toString())?.let {
                InnerTube.request("browse", "onResponseReceivedActions.appendContinuationItemsAction.continuationItems($PLAYLIST_ITEM)", JSONObject().put("continuation", it.groupValues[1]))
            }
        }
        Playlist(title, pages.take(MAX_PLAYLIST_PAGES).flatMap { videosIn(it) }.toList())
    }

    private fun videosIn(page: JSONObject): List<Video> =
        page.objectsNamed("lockupViewModel").map { video ->
            Video(video.getString("contentId"), video.objectsNamed("title").single().getString("content"))
        }
}
