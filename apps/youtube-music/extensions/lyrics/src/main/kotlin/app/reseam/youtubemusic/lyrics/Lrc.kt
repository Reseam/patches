// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.lyrics

private val TIMED_LINE = Regex("""\[(\d+):(\d+(?:\.\d+)?)](.*)""")
private const val INSTRUMENTAL = "♪"

/** Lyrics in the LRC format, each line lasting until the next one or the song's end. */
internal fun timedLines(lrc: String, songMilliseconds: Long): List<Line> {
    val lines = lrc.lines().mapNotNull(TIMED_LINE::matchEntire).map { match ->
        val (minutes, seconds, text) = match.destructured
        ((minutes.toLong() * 60 + seconds.toDouble()) * 1000).toLong() to text.trim().ifEmpty { INSTRUMENTAL }
    }
    return lines.mapIndexed { index, (start, text) ->
        val end = lines.getOrNull(index + 1)?.first ?: songMilliseconds
        Line(text, start, maxOf(start, end))
    }
}

internal fun plainLines(lyrics: String): List<Line> = lyrics.trim().lines().map { Line(it.trim(), null, null) }
