// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.ailabels

import app.reseam.ailabels.Post
import app.reseam.youtube.captions.downloadCues
import app.reseam.youtube.core.InnerTube
import app.reseam.youtube.litho.VideoLookup

private const val DOMAIN = "youtube"

/** `>>` before a new speaker, and sounds such as `[music]`. */
private val CAPTION_MARKS = Regex(">>|\\[[^\\]]*]")
private val SPACE = Regex("\\s+")

/** What is said in each video, null for one without captions of its own. */
internal val transcripts = VideoLookup("Transcript", ::transcript)

private fun transcript(videoId: String): Post? {
    val captions = InnerTube.captions(videoId)
    val spoken = captions.spoken ?: return null
    return Post(
        domain = DOMAIN,
        id = videoId,
        text = downloadCues(spoken.url).joinToString(" ") { it.text }.replace(CAPTION_MARKS, " ").replace(SPACE, " ").trim(),
        url = "https://www.youtube.com/watch?v=$videoId",
        authorId = captions.channelId,
        authorName = captions.author,
        createdAtMillis = null,
        images = emptyList(),
        title = captions.title,
    )
}
