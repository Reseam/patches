// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.litho

import java.util.WeakHashMap

/** What [read] finds in a tree. All components of a tree share its bytes, so each tree is read once. */
class TreeFact<T>(private val read: (ByteArray) -> T) {
    private val known = WeakHashMap<ByteArray, T>()

    operator fun get(tree: ByteArray): T {
        synchronized(known) { if (tree in known) return known.getValue(tree) }
        return read(tree).also { synchronized(known) { known[tree] = it } }
    }
}
