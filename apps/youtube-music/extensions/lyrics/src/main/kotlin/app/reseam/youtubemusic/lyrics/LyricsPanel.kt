// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.lyrics

import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.decodeUrlToken
import app.reseam.youtube.core.toUrlToken

// YouTube Music only sends the layout for lyrics along with lyrics, so another song's panel lends it.
private const val TEMPLATE_LYRICS = "t_nrSrgdb36ft-1"

private val LYRICS = listOf(2, 138681066, 3, 153515154, 172660663, 1, 168777401, 5, 465160965, 4)
// YouTube ignores this field.
private const val SONG = 1999
private const val LINE = 1
private const val LINE_TEXT = 1
private const val SOURCE = 2
// The sheet that picks lines to share holds the lines once more.
private const val LINE_PICKER = 15
private const val TRANSLATE_BUTTON = 24
// Tokens the button sends to get what it shows below the lines.
private const val TRANSLATION = 25
private const val PRONUNCIATION = 28

/** [end] and [start] are null when the lyrics have no times. */
internal class Line(val text: String, val start: Long?, val end: Long?)

internal object LyricsPanel {
    /** The parameters of a panel for [videoId], with the layout of the song that lends it. */
    fun params(videoId: String): String =
        Proto.Writer().message(177) { string(1, TEMPLATE_LYRICS) }.string(SONG, videoId).toUrlToken()

    /** The song that [params] made, null for the app's own parameters. */
    fun song(params: String): String? = Proto.string(params.decodeUrlToken(), SONG)

    fun isTemplate(panel: ByteArray): Boolean =
        ProtoTree.bytesAt(panel, LYRICS)?.decodeToString(throwOnInvalidSequence = false)?.contains(TEMPLATE_LYRICS) == true

    fun withLines(panel: ByteArray, lines: List<Line>, source: String?): ByteArray =
        ProtoTree.rewriteAt(panel, LYRICS) { lyrics ->
            val removed = listOf(LINE, LINE_PICKER, TRANSLATE_BUTTON, TRANSLATION, PRONUNCIATION).associateWith { null }
            val others = Proto.replace(lyrics, removed + (SOURCE to source?.encodeToByteArray()))
            lines.foldIndexed(Proto.Writer()) { index, writer, line -> writer.message(LINE, encoded(line, index)) }.toByteArray() + others
        }

    fun texts(panel: ByteArray): List<String> =
        ProtoTree.bytesAt(panel, LYRICS)?.let(Proto::fields).orEmpty().filter { it.number == LINE }.map { Proto.string(checkNotNull(it.bytes), LINE_TEXT).orEmpty() }

    fun withTexts(panel: ByteArray, texts: List<String>): ByteArray {
        val remaining = texts.iterator()
        return ProtoTree.rewriteAt(panel, LYRICS + LINE) { line -> Proto.rewriteLength(line) { number, value -> if (number == LINE_TEXT) remaining.next().encodeToByteArray() else value } }
    }

    /** The [panel] without the app's own translation. Its button stays when it also shows the pronunciation. */
    fun withoutTranslation(panel: ByteArray): ByteArray =
        ProtoTree.rewriteAt(panel, LYRICS) { lyrics ->
            val unused = if (Proto.bytes(lyrics, PRONUNCIATION) == null) listOf(TRANSLATION, TRANSLATE_BUTTON) else listOf(TRANSLATION)
            Proto.replace(lyrics, unused.associateWith { null })
        }

    private fun encoded(line: Line, index: Int): Proto.Writer {
        val writer = Proto.Writer().string(LINE_TEXT, line.text)
        if (line.start == null || line.end == null) return writer
        return writer.message(2) { number(1, line.start).number(2, line.end).message(3) { string(1, "$index") } }
    }
}
