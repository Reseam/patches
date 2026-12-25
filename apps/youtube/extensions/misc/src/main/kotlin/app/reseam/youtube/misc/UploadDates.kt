// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.misc

import android.text.format.DateFormat
import app.reseam.runtime.Export
import app.reseam.youtube.core.InnerTube
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.litho.Card
import app.reseam.youtube.litho.CardLines
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.litho.VideoLockup
import app.reseam.youtube.litho.VideoLookup
import app.reseam.youtube.settings.FeedSettings
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val published = VideoLookup("UploadDate") { videoId -> InnerTube.publishDate(videoId)?.let { OffsetDateTime.parse(it).toInstant() } }

@Export
class UploadDatesFilter : Filter() {
    init {
        Card.entries.forEach { card -> addTreeRewrite(card.tree) { withUploadDate(card, it) } }
    }
}

private fun withUploadDate(card: Card, tree: ByteArray): ByteArray {
    if (FeedSettings.uploadDates.value.isEmpty()) return tree
    val videoId = card.tap(tree)?.videoId ?: return tree
    // A live or upcoming video has no length, and says how many are watching where others say their age.
    if ((card == Card.LOCKUP || card == Card.PLAYLIST_ROW) && VideoLockup.of(tree)?.durationSeconds == null) return tree
    return card.withAge(tree) { published[videoId]?.let { label(it, card) } }
}

/** The date in the chosen form, or null for a video so new that its age says more. */
private fun label(uploaded: Instant, card: Card): String? {
    // A new card cuts its line off after about ten characters, to leave room for the buttons beside it.
    val day = if (card == Card.NEW_LOCKUP) "yyMd" else "yMMMd"
    val (skeleton, newest) = if (FeedSettings.uploadDates.value == "MONTH") "yMMM" to Duration.ofDays(30) else day to Duration.ofDays(1)
    if (Duration.between(uploaded, Instant.now()) < newest) return null
    val locale = Locale.getDefault()
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale).withZone(ZoneId.systemDefault()).format(uploaded)
}

private val COMPACT_DETAILS = listOf(25, 1, 2)
private const val COMPACT_PLAIN = 3
private const val COMPACT_STYLED = 66
private val SHORT_DETAILS = listOf(17, 23, 4, 1, 2)

private const val TEXT = 1
private const val ICON_RUN = 8
private const val RUN_START = 1

/** Puts [date] where the card says how long ago the video was uploaded; it is asked for only when the card does. */
private fun Card.withAge(tree: ByteArray, date: () -> String?): ByteArray =
    when (this) {
        Card.NEW_LOCKUP -> ProtoTree.rewriteAt(tree, element + CardLines.NEW_LOCKUP + CardLines.LINE) { rowWithDate(it, date) }
        Card.LOCKUP, Card.PLAYLIST_ROW -> ProtoTree.rewriteAt(tree, element + listOf(18, 1, 21) + CardLines.LINES + CardLines.LINE) { rowWithDate(it, date) }
        Card.COMPACT_VIDEO -> ProtoTree.rewriteAt(tree, element + COMPACT_DETAILS) { details ->
            Proto.rewriteLength(details) { number, value ->
                when (number) {
                    COMPACT_PLAIN -> value.decodeToString().let { text -> dated(text, date)?.encodeToByteArray() } ?: value
                    COMPACT_STYLED -> textWithDate(value, date)
                    else -> value
                }
            }
        }
        Card.SHORT -> ProtoTree.rewriteAt(tree, element + SHORT_DETAILS) { textWithDate(it, date) }
    }

// The row holds "Channel   3.5M   6y ago" as one entry, or the views, marked by their icon, and the age as two.
private fun rowWithDate(row: ByteArray, date: () -> String?): ByteArray {
    val entries = Proto.fields(row).filter { it.number == CardLines.ENTRY && it.wireType == Proto.WIRE_LENGTH }.map { checkNotNull(it.bytes) }
    val ageAlone = entries.getOrNull(entries.lastIndex - 1)?.let { Proto.bytes(it, CardLines.ENTRY_ICON) } != null
    var index = 0
    return Proto.rewriteLength(row) { number, entry ->
        if (number != CardLines.ENTRY) return@rewriteLength entry
        val isLast = index++ == entries.lastIndex
        ProtoTree.rewriteAt(entry, listOf(CardLines.ENTRY_TEXT)) { text ->
            if (!ageAlone) textWithDate(text, date)
            else if (isLast) date()?.let { Proto.replace(text, mapOf(TEXT to it.encodeToByteArray())) } ?: text
            else text
        }
    }
}

private fun textWithDate(message: ByteArray, date: () -> String?): ByteArray {
    val text = Proto.string(message, TEXT) ?: return message
    val age = ageIn(text) ?: return message
    val dated = dated(text, date) ?: return message
    return Proto.rewriteLength(message) { number, value ->
        when (number) {
            TEXT -> dated.encodeToByteArray()
            ICON_RUN -> Proto.rewriteNumber(value, RUN_START) { if (it > age.last) it + dated.length - text.length else it }
            else -> value
        }
    }
}

private fun dated(text: String, date: () -> String?): String? = ageIn(text)?.let { age -> date()?.let { text.replaceRange(age, it) } }

private val GAP = Regex(" {3,}")
private val DOT = Regex(" · ")

// Parts are apart by gaps in newer rows and by dots in older ones: the channel, or nothing where the page is about it,
// then the views and the age. Return YouTube Dislike adds the likes after that. Two parts are the views and the age when
// the first has a number, and otherwise the channel and its views.
private fun ageIn(text: String): IntRange? {
    val gaps = GAP.findAll(text).toList()
    val separators = gaps.ifEmpty { DOT.findAll(text).toList() }.map { it.range }
    val age = when {
        separators.isEmpty() -> return null
        separators.size == 1 -> separators[0].takeIf { first -> text.substring(0, first.first).any(Char::isDigit) } ?: return null
        gaps.isEmpty() -> separators.last()
        else -> separators[1]
    }
    return age.last + 1 until (separators.firstOrNull { it.first > age.last }?.first ?: text.length)
}
