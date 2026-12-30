// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.runtime.TextValue
import app.reseam.youtube.litho.Card
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.litho.FilterRule
import app.reseam.youtube.litho.TreeFact
import app.reseam.youtube.settings.FilterSettings

// A hidden root alone comes back when the feed is laid out again, such as after a rotation, so every component
// of the card is hidden.
@Export
class DurationFilter : Filter() {
    init {
        if (shortest != null || longest != null)
            addPathCallbacks(FilterRule(null, *singleCards) { it.isCardPart && isRecommended(it.buffer) && outsideLength[it.buffer] })
    }
}

private val shortest = minutes(FilterSettings.hideVideosShorterThan)
private val longest = minutes(FilterSettings.hideVideosLongerThan)
private val outsideLength = TreeFact(::isOutsideLength)

private fun isOutsideLength(tree: ByteArray): Boolean {
    val seconds = Card.of(tree)?.lengthSeconds(tree) ?: return false
    return (shortest != null && seconds < shortest * 60) || (longest != null && seconds > longest * 60)
}

private fun minutes(setting: TextValue): Long? = setting.value.toLongOrNull()?.takeIf { it > 0 }
