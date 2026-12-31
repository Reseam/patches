// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RelatedVideos")

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.youtube.litho.CardFacts
import app.reseam.youtube.litho.identifierOf
import app.reseam.youtube.player.EngagementPanel
import app.reseam.youtube.player.PlayerType

internal val relatedVideos = arrayOf("video_lockup_with_attachment.e", "compact_video.e")

/** Related videos and the posts between them use the feeds' components; only the open watch page tells them apart. */
internal fun isWatchPage(): Boolean =
    PlayerType.current == PlayerType.WATCH_WHILE_MAXIMIZED && EngagementPanel.openPanelId.isEmpty()

/** The element [row] draws, null for a row of the app's own views. */
@Export external fun elementOf(row: Any): ByteArray?

/** The list never recycles a hidden row, which has no height, and slows down with every page it loads. */
@Export
fun withoutRelated(rows: List<Any>): List<Any> {
    if (!isWatchPage()) return rows
    val others = rows.filterNot(::isRelated)
    if (others.size == rows.size) return rows
    // The app reads the first row of a section made of one item without a check.
    return others.withoutExtraDividers().ifEmpty { rows.take(1) }
}

// A feed can load behind the open video, and its cards name their page.
private fun isRelated(row: Any): Boolean =
    isDrawnBy(row, *relatedVideos, *communityPosts) && elementOf(row)?.let(CardFacts.originPage::get) == null

private fun List<Any>.withoutExtraDividers(): List<Any> =
    filterIndexed { index, row -> !isDivider(row) || (index > 0 && !isDivider(this[index - 1])) }

private fun isDivider(row: Any): Boolean = isDrawnBy(row, "cell_divider.e")

private fun isDrawnBy(row: Any, vararg components: String): Boolean {
    val identifier = elementOf(row)?.let(::identifierOf) ?: return false
    return components.any { it in identifier }
}
