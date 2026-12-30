// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

import org.json.JSONObject

private const val SEARCH_RESULTS =
    "contents.twoColumnSearchResultsRenderer.primaryContents.sectionListRenderer.contents.itemSectionRenderer.contents"
private const val ONLY_CHANNELS = "EgIQAg=="
private const val PICTURE_SIZE = "=s176-c"

object Channels {
    class Channel(val id: String, val name: String = "", val handle: String = "", val picture: String = "")

    /** The channel's handle with its @. */
    fun handle(channelId: String, result: (String?) -> Unit) =
        InnerTube.lookup(result) { channel(channelId)?.handle?.takeIf { it.startsWith("@") } }

    /** Blocks until it arrives. */
    fun channel(channelId: String): Channel? = InnerTube.readOrNull {
        InnerTube.request("browse", "metadata.channelMetadataRenderer(title,vanityChannelUrl,avatar.thumbnails.url)", JSONObject().put("browseId", channelId))
            .optJSONObject("metadata")
            ?.optJSONObject("channelMetadataRenderer")
            ?.let { Channel(channelId, it.getString("title"), it.optString("vanityChannelUrl").substringAfterLast('/'), pictureIn(it.getJSONObject("avatar"))) }
    }

    /** Blocks until they arrive. */
    fun search(query: String): List<Channel>? = InnerTube.readOrNull {
        val found = InnerTube.request("search", "$SEARCH_RESULTS.channelRenderer(channelId,title,subscriberCountText,thumbnail.thumbnails.url)", JSONObject().put("query", query).put("params", ONLY_CHANNELS))
        found.objectsNamed("channelRenderer").map {
            // The handle comes in the place of the subscriber count.
            Channel(it.getString("channelId"), it.getJSONObject("title").getString("simpleText"), it.optJSONObject("subscriberCountText")?.optString("simpleText").orEmpty(), pictureIn(it.getJSONObject("thumbnail")))
        }
    }

    private fun pictureIn(sizes: JSONObject): String =
        "https:" + sizes.getJSONArray("thumbnails").getJSONObject(0).getString("url").removePrefix("https:").substringBefore("=s") + PICTURE_SIZE
}
