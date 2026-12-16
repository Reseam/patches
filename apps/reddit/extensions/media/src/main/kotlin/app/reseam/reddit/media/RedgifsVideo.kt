// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RedgifsVideo")

package app.reseam.reddit.media

import app.reseam.redditclient.playlist
import app.reseam.runtime.Export
import com.reddit.domain.model.LinkMedia
import com.reddit.domain.model.LinkMediaSynthesis
import com.reddit.domain.model.Preview
import com.reddit.domain.model.RedditVideo

// A Redgifs post can hold Reddit's silent copy of the video in three places, and screens differ in which they play.
// Each function gives one back with Redgifs' own video when [url], the post's link, leads to one.

@Export
fun mediaWithSound(media: LinkMedia?, url: String?): LinkMedia? {
    val copy = media?.redditVideo ?: return media
    val playlist = playlist(url) ?: return media
    return LinkMedia(copy.streaming(playlist), media.obfuscatedStill, media.video)
}

@Export
fun previewWithSound(preview: Preview?, url: String?): Preview? {
    val copy = preview?.redditVideoPreview ?: return preview
    val playlist = playlist(url) ?: return preview
    return Preview(preview.images, copy.streaming(playlist))
}

@Export
fun synthesisWithSound(synthesis: LinkMediaSynthesis?, url: String?): LinkMediaSynthesis? {
    val playlist = playlist(url) ?: return synthesis
    return synthesis?.run {
        LinkMediaSynthesis(state, mediaId, width, height, playlist, playlist, stillUrl, null, null, experimentVariant)
    }
}

private fun RedditVideo.streaming(playlist: String) =
    RedditVideo(
        null, playlist, duration, fallBackUrl, height, width, playlist, false, scrubbedMediaUrl, transcodingStatus,
        downloadUrl, null,
    )
