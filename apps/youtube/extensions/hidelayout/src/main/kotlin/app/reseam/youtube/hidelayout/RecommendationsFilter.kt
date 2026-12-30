// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.litho.FilterRule
import app.reseam.youtube.litho.TreeFact
import app.reseam.youtube.litho.bytesInElement

private const val SHELF = "horizontal_shelf"
private val SHELF_CONTENT = listOf(1, 168777401, 5, 312131490, 20)
private val SHELF_ITEMS = setOf(9, 17)

/** Hides some of what YouTube recommends. A shelf keeps its cards in its own tree, so they are taken out of it. */
abstract class RecommendationsFilter : Filter() {
    /** Hides the cards that are [isUnwanted] while the filter [isOn], and leaves only the [wantedInShelf] of a shelf's. */
    protected fun hideRecommendations(
        isOn: () -> Boolean,
        isUnwanted: (ByteArray) -> Boolean,
        wantedInShelf: (List<ByteArray>) -> List<ByteArray> = { it.filterNot(isUnwanted) },
    ) {
        addPathCallbacks(
            FilterRule(null, *recommendations) { isOn() && it.isCardPart && isRecommended(it.buffer) && isUnwanted(it.buffer) },
            FilterRule(null, "$SHELF.e") { isOn() && it.isCardPart && isEmptyShelf[it.buffer] },
        )
        addTreeRewrite(SHELF) { tree -> if (isOn() && isRecommended(tree)) shelfWith(wantedInShelf, tree) else tree }
    }
}

private val isEmptyShelf = TreeFact { tree -> bytesInElement(tree, SHELF_CONTENT)?.let { itemsOf(it).isEmpty() } == true }

private fun itemsOf(shelf: ByteArray): List<ByteArray> = Proto.fields(shelf).filter { it.number in SHELF_ITEMS }.mapNotNull { it.bytes }

private fun shelfWith(wanted: (List<ByteArray>) -> List<ByteArray>, tree: ByteArray): ByteArray =
    ProtoTree.rewriteAt(tree, SHELF_CONTENT) { shelf ->
        val kept = wanted(itemsOf(shelf))
        Proto.rewriteLength(shelf) { number, item -> item.takeIf { number !in SHELF_ITEMS || kept.any(item::contentEquals) } }
    }
