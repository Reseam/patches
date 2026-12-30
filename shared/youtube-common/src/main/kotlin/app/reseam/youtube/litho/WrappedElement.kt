// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.litho

import app.reseam.youtube.core.ProtoTree

private val WRAPPED = listOf(3)

/** The value at [path] of the element [tree] is about. Filters get it inside the elements that wrap it, tree rewrites without them. */
tailrec fun bytesInElement(tree: ByteArray, path: List<Int>): ByteArray? {
    ProtoTree.bytesAt(tree, path)?.let { return it }
    val wrapped = ProtoTree.bytesAt(tree, WRAPPED) ?: return null
    return bytesInElement(wrapped, path)
}
