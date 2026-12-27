// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.twitch.embeddedads

import java.net.URI
import kotlin.math.abs

private const val STREAM_INFO = "#EXT-X-STREAM-INF:"
private const val MEDIA_SEQUENCE = "#EXT-X-MEDIA-SEQUENCE:"
private const val TARGET_DURATION = "#EXT-X-TARGETDURATION:"
private const val PREFETCH = "#EXT-X-TWITCH-PREFETCH:"
private const val DATE_TIME = "#EXT-X-PROGRAM-DATE-TIME:"
private const val INITIALIZATION = "#EXT-X-MAP:"
private const val DISCONTINUITY = "#EXT-X-DISCONTINUITY"
private const val END = "#EXT-X-ENDLIST"
private const val SEGMENT = "#EXTINF:"
private const val LIVE_TITLE = ",live"

private val resolutionAttribute = Regex("""[:,]RESOLUTION=([^,]*)""")
private val frameRateAttribute = Regex("""[:,]FRAME-RATE=([^,]*)""")
private val codecAttribute = Regex("""[:,]CODECS="([^".,]*)""")
private val uriAttribute = Regex("""URI="([^"]*)"""")

internal class Variant(val url: String, val resolution: String?, val frameRate: String?, val codec: String?) {
    val pixels = resolution?.split('x')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 2 }?.let { it[0] * it[1] } ?: 0
}

internal fun variantsOf(master: String): List<Variant> {
    val lines = master.lines()
    return lines.indices.mapNotNull { index ->
        val info = lines[index]
        val url = lines.getOrNull(index + 1)?.trim()
        if (!info.startsWith(STREAM_INFO) || url.isNullOrEmpty() || url.startsWith("#")) return@mapNotNull null
        Variant(
            url,
            resolutionAttribute.find(info)?.groupValues?.get(1),
            frameRateAttribute.find(info)?.groupValues?.get(1),
            codecAttribute.find(info)?.groupValues?.get(1),
        )
    }
}

/** The variant of the same codec closest in size and frame rate to [wanted], or null when none shares its codec. */
internal fun closest(variants: List<Variant>, wanted: Variant): Variant? =
    variants
        .filter { it.codec == wanted.codec }
        .minWithOrNull(compareBy({ abs(it.pixels - wanted.pixels) }, { it.frameRate != wanted.frameRate }))

// A stitched ad replaces live segments, whose titles say live, and Twitch tags it as stitched.
internal fun hasStitchedAd(playlist: String): Boolean =
    (playlist.contains("stitched") || playlist.contains("X-TV-TWITCH-AD")) &&
        playlist.lineSequence().any { it.startsWith(SEGMENT) && !it.trimEnd().endsWith(LIVE_TITLE) }

/** The number that follows the last segment [playlist] lists. */
internal fun nextNumber(playlist: String): Int {
    val lines = playlist.lines()
    val first = lines.firstOrNull { it.startsWith(MEDIA_SEQUENCE) }?.substringAfter(':')?.trim()?.toIntOrNull() ?: 0
    // The player also loads the segments Twitch announces ahead of time.
    return first + lines.count { it.startsWith(SEGMENT) || it.startsWith(PREFETCH) }
}

private class Segment(val initialization: String?, val tags: List<String>, val url: String)

/** The media playlist at [url] of a broadcast's recording, which lists every segment since the broadcast began. */
internal class Recording(playlist: String, url: String) {
    private val targetDuration: String
    private val segments: List<Segment>
    val ended: Boolean

    val size
        get() = segments.size

    init {
        val base = URI(url)
        val lines = playlist.lines().map(String::trim)
        targetDuration = lines.first { it.startsWith(TARGET_DURATION) }
        ended = END in lines
        var initialization: String? = null
        val tags = mutableListOf<String>()
        segments = buildList {
            for (line in lines) {
                when {
                    line.startsWith(INITIALIZATION) ->
                        initialization = uriAttribute.replace(line) { "URI=\"${base.resolve(it.groupValues[1])}\"" }
                    line.startsWith(SEGMENT) -> tags += line.substringBefore(',') + LIVE_TITLE
                    line.startsWith(DATE_TIME) || line == DISCONTINUITY -> tags += line
                    line.isNotEmpty() && !line.startsWith("#") -> {
                        add(Segment(initialization, tags.toList(), base.resolve(line).toString()))
                        tags.clear()
                    }
                }
            }
        }
    }

    /** The segments from [first] on as a live playlist, which gives the first of them [number]. */
    fun liveFrom(first: Int, number: Int): String = buildString {
        appendLine("#EXTM3U")
        appendLine("#EXT-X-VERSION:6")
        appendLine(targetDuration)
        appendLine("$MEDIA_SEQUENCE$number")
        appendLine(DISCONTINUITY)
        var initialization: String? = null
        for (segment in segments.drop(first)) {
            if (segment.initialization != null && segment.initialization != initialization) appendLine(segment.initialization)
            initialization = segment.initialization
            segment.tags.forEach(::appendLine)
            appendLine(segment.url)
        }
    }
}
