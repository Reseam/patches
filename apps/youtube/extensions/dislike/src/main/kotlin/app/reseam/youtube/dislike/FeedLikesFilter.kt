// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.dislike

import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.formatCount
import app.reseam.youtube.core.formatPercentage
import app.reseam.youtube.core.string
import app.reseam.youtube.litho.Card
import app.reseam.youtube.litho.CardLines
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.litho.bytesInElement
import app.reseam.youtube.litho.valueOrRenderLater
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.settings.YouTubeStrings

private const val TEXT = 1
private const val ICON = 8
private const val ICON_START = 1
private val ICON_NAME = listOf(3, 1, 158796345, 1, 1, 3, 2)
private const val LIKE_ICON = "yt_outline_thumb_up_black_24"
private const val SEPARATOR = "   "
private const val ICON_SPACE = "   "
// Android may break a line on either side of a drawn icon; this keeps the likes on the icon's line.
private const val WORD_JOINER = "\u2060"

@Export
class FeedLikesFilter : Filter() {
    init {
        addTreeRewrite(Card.LOCKUP.tree, ::withLikes)
    }
}

private val FIRST_ROW = Card.LOCKUP.element + Card.LOCKUP_LINES + listOf(CardLines.LINE, CardLines.ENTRY, CardLines.ENTRY_TEXT, TEXT)

private fun withLikes(tree: ByteArray): ByteArray {
    if (!VideoSettings.rydEnabled.value || !VideoSettings.rydFeedLikes.value) return tree
    val videoId = Card.LOCKUP.tap(tree)?.videoId ?: return tree
    val row = bytesInElement(tree, FIRST_ROW)?.decodeToString() ?: return tree
    val votes = getFetchForVideoId(videoId).votes.valueOrRenderLater()?.takeIf { it.likeCount + it.dislikeCount > 0 } ?: return tree
    val likes = YouTubeStrings.rydFeedLikesText(formatCount(votes.likeCount), formatPercentage(1 - votes.dislikePercentage))
    return ProtoTree.rewriteDeep(tree) { _, value -> rowWithLikes(value, row, likes) }
}

// A copy of the views icon keeps YouTube's color and size.
private fun rowWithLikes(message: ByteArray, row: String, likes: String): ByteArray? {
    val fields = Proto.fieldsOrNull(message) ?: return null
    if (fields.string(TEXT) != row) return null
    val icon = fields.firstOrNull { it.number == ICON && it.wireType == Proto.WIRE_LENGTH }?.bytes ?: return null
    if (ProtoTree.bytesAt(icon, ICON_NAME) == null) return null
    val likeIcon =
        ProtoTree.rewriteAt(icon, ICON_NAME) { LIKE_ICON.encodeToByteArray() }
            .let { Proto.rewriteNumber(it, ICON_START) { (row.length + SEPARATOR.length).toLong() } }
    val text = "$row$SEPARATOR$ICON_SPACE$WORD_JOINER$likes".encodeToByteArray()
    return Proto.rewriteLength(message) { number, value -> if (number == TEXT) text else value } + Proto.Writer().bytes(ICON, likeIcon).toByteArray()
}
