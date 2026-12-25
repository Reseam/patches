// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.litho.Card
import app.reseam.youtube.litho.CardLines
import app.reseam.youtube.settings.FeedSettings
import app.reseam.youtube.settings.PlayerSettings

/**
 * A new card without the views and the age the settings hide. Older cards hold both in one text, which the subtitle
 * hook cuts as litho builds it; RenderNext draws new cards and builds their text in native code.
 */
internal fun withoutHiddenCardLines(tree: ByteArray): ByteArray {
    val hideViews = FeedSettings.hideViewCount.value
    val hideAge = PlayerSettings.hideUploadTime.value
    if (!hideViews && !hideAge) return tree
    return ProtoTree.rewriteAt(tree, Card.NEW_LOCKUP.element + CardLines.NEW_LOCKUP) { lines ->
        Proto.rewriteLength(lines) { number, line -> if (number == CardLines.LINE) lineWithout(line, hideViews, hideAge) else line }
    }
}

private fun lineWithout(line: ByteArray, hideViews: Boolean, hideAge: Boolean): ByteArray? {
    val entries = Proto.fields(line).filter { it.number == CardLines.ENTRY && it.wireType == Proto.WIRE_LENGTH }
    val views = entries.lastIndex - 1
    if (views < 0 || Proto.bytes(checkNotNull(entries[views].bytes), CardLines.ENTRY_ICON) == null) return line
    if (hideViews && hideAge && views == 0) return null
    var position = 0
    return Proto.rewriteLength(line) { number, entry ->
        if (number != CardLines.ENTRY) return@rewriteLength entry
        val hidden = position == views && hideViews || position == views + 1 && hideAge
        position++
        entry.takeUnless { hidden }
    }
}
