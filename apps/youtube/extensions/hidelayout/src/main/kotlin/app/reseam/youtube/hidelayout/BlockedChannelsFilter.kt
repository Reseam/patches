// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.youtube.core.Videos
import app.reseam.youtube.litho.Card
import app.reseam.youtube.litho.CardFacts
import app.reseam.youtube.litho.TreeFact
import app.reseam.youtube.litho.VideoLookup

// Shorts on Home do not name their channel, so it is asked.
private val channelOfShort = VideoLookup("ShortChannel", Videos::channelIdOf)
private val shortId = TreeFact { card -> Card.SHORT.takeIf { it == Card.of(card) }?.tap(card)?.videoId }

@Export
class BlockedChannelsFilter : RecommendationsFilter() {
    init {
        hideRecommendations(BlockedChannels::canChange, ::isBlocked, ::withoutBlocked)
    }

    // Some items don't name their channel. They go with the others when all of those are blocked.
    private fun withoutBlocked(items: List<ByteArray>): List<ByteArray> {
        val named = items.filter { CardFacts.channelId[it] != null }
        val blocked = named.filter { CardFacts.channelId[it]?.let(BlockedChannels::hides) == true }
        return if (named.isNotEmpty() && blocked.size == named.size) emptyList() else items - blocked.toSet()
    }

    private fun isBlocked(card: ByteArray): Boolean {
        val channelId = CardFacts.channelId[card] ?: card.takeIf { BlockedChannels.all.isNotEmpty() }?.let(shortId::get)?.let(channelOfShort::get)
        return channelId != null && BlockedChannels.hides(channelId)
    }
}
