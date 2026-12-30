// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.litho.Card
import app.reseam.youtube.litho.CardLines
import app.reseam.youtube.settings.FeedSettings
import app.reseam.youtube.settings.PlayerSettings

/** A new card without the views and the age the settings hide. The subtitle hook does it for older cards, which litho draws. */
internal fun withoutHiddenCardLines(tree: ByteArray): ByteArray {
    val hideViews = FeedSettings.hideViewCount.value
    val hideAge = PlayerSettings.hideUploadTime.value
    if (!hideViews && !hideAge) return tree
    return ProtoTree.rewriteAt(tree, Card.NEW_LOCKUP.element + CardLines.NEW_LOCKUP) { lines ->
        Proto.rewriteLength(lines) { number, line -> if (number == CardLines.LINE) lineWithout(line, hideViews, hideAge) else line }
    }
}

private fun lineWithout(line: ByteArray, hideViews: Boolean, hideAge: Boolean): ByteArray? {
    val age = CardLines.agePosition(line) ?: return line
    val views = age - 1
    if (hideViews && hideAge && views == 0) return null
    return CardLines.rewriteEntries(line) { position, entry ->
        entry.takeUnless { hideViews && position == views || hideAge && position == age }
    }
}
