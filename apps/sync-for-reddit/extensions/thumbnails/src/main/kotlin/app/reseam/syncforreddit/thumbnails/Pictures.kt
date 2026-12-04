// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.syncforreddit.thumbnails

import app.reseam.redditclient.BROWSER_USER_AGENT
import app.reseam.redditclient.HttpFetch
import app.reseam.redditclient.anonymousToken
import org.json.JSONObject

internal object Pictures {
    private const val IMGUR_ALBUM = "imgur-album-"
    private const val REDGIFS = "redgifs-"
    private const val GFYCAT = "gfycat-"

    private const val PAGE_HEAD_CHARS = 256 * 1024

    private val fetch = HttpFetch(BROWSER_USER_AGENT)
    private val metaTag = Regex("<meta\\s[^>]*>", RegexOption.IGNORE_CASE)
    private val attribute = Regex("(\\w[\\w:-]*)\\s*=\\s*(\"[^\"]*\"|'[^']*')")
    // In order of preference: Open Graph names the page's own picture, the Twitter tags often a resized copy.
    private val pictureProperties = listOf("og:image", "og:image:url", "twitter:image", "twitter:image:src")

    /** Null when the source has no picture, as for Gfycat, which closed in 2023. */
    fun of(source: String): String? =
        when {
            source.startsWith(IMGUR_ALBUM) -> imgurAlbumCover(source.removePrefix(IMGUR_ALBUM))
            source.startsWith(REDGIFS) -> redgifsThumbnail(source.removePrefix(REDGIFS))
            source.startsWith(GFYCAT) -> null
            else -> pagePicture(source)
        }

    // The album page names its cover, and needs no API key: Sync's own is over imgur's rate limit.
    private fun imgurAlbumCover(album: String): String? = pagePicture("https://imgur.com/a/$album")

    private fun redgifsThumbnail(gif: String): String? {
        val gifUrl = "https://api.redgifs.com/v2/gifs/${gif.lowercase()}"
        val urls = JSONObject(fetch.get(gifUrl, "Bearer ${anonymousToken(BROWSER_USER_AGENT)}")).getJSONObject("gif").getJSONObject("urls")
        return urls.optString("thumbnail").ifEmpty { urls.optString("poster") }.ifEmpty { null }
    }

    private fun pagePicture(page: String): String? {
        val head = fetch.get(page).take(PAGE_HEAD_CHARS)
        val pictures = metaTag.findAll(head).map { attributes(it.value) }
            .filter { !it["content"].isNullOrBlank() }
            .groupBy({ (it["property"] ?: it["name"])?.lowercase() }, { it.getValue("content") })
        return pictureProperties.firstNotNullOfOrNull { pictures[it]?.first() }?.replace("&amp;", "&")
    }

    private fun attributes(tag: String): Map<String, String> =
        attribute.findAll(tag).associate { it.groupValues[1].lowercase() to it.groupValues[2].trim('"', '\'') }
}
