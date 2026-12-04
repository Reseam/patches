// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later


@file:JvmName("RedditVideos")

package app.reseam.redditclient

import android.net.Uri
import app.reseam.runtime.Export
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

private const val VIDEO_HOST = "v.redd.it"

/** Null for a video without sound. */
@Export
fun audioTrackFor(videoUrl: String?): String? {
    if (videoUrl?.let(Uri::parse)?.host != VIDEO_HOST) return null
    val base = videoBase(videoUrl)
    return bestAudioTrack(manifest("$base/DASHPlaylist.mpd"))?.let { "$base/$it" }
}

@Export
fun videoBase(url: String): String {
    val uri = Uri.parse(url)
    if (uri.host != VIDEO_HOST) return url
    return uri.buildUpon().path(uri.pathSegments.first()).clearQuery().build().toString()
}

@Export
fun bestVideoTrack(manifest: Element?): String? = bestTrack(manifest, audio = false)

@Export
fun bestAudioTrack(manifest: Element?): String? = bestTrack(manifest, audio = true)

/** For an app that looks for "audio" in a manifest's stream file names, which Reddit now writes in upper case. */
@Export
fun containsIgnoringCase(text: String, part: CharSequence): Boolean = text.contains(part, ignoreCase = true)

private fun manifest(url: String): Element =
    DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(HttpFetch().get(url).byteInputStream()).documentElement

private fun bestTrack(manifest: Element?, audio: Boolean): String? {
    val representations = manifest?.getElementsByTagName("Representation") ?: return null
    return (0 until representations.length)
        .map { representations.item(it) as Element }
        .filter { (it.isAudio() || (it.parentNode as? Element)?.isAudio() == true) == audio }
        .maxByOrNull { it.getAttribute("bandwidth").toLongOrNull() ?: 0L }
        ?.getElementsByTagName("BaseURL")?.item(0)?.textContent?.trim()
}

private fun Element.isAudio(): Boolean =
    getAttribute("contentType") == "audio" || getAttribute("mimeType").startsWith("audio/")
