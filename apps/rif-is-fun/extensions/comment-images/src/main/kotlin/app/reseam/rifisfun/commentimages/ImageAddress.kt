// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.rifisfun.commentimages

import android.net.Uri

private val redditHosts = setOf("i.redd.it", "preview.redd.it")
private val imageFormats = setOf("jpg", "jpeg", "png", "gif", "webp")

/** Where the image a comment's [link] stands for loads from, or null when it is an ordinary link. */
internal fun imageAddress(link: String): String? {
    val uri = Uri.parse(link)
    val name = uri.lastPathSegment ?: return null
    return when {
        uri.host in redditHosts && name.substringAfterLast('.').lowercase() in imageFormats -> link
        // Reddit's GIF button links to a Giphy page, whose address ends in the GIF's ID.
        uri.host == "giphy.com" && uri.pathSegments.first() == "gifs" ->
            "https://i.giphy.com/media/${name.substringAfterLast('-')}/200.webp"
        else -> null
    }
}
