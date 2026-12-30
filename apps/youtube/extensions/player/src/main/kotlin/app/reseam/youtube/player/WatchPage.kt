// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.player

import app.reseam.runtime.Export

/** Where the watch page is; unlike [PlayerType] it also covers a miniplayer that has not loaded its video yet. */
enum class WatchPage {
    // In the order YouTube numbers them.
    CLOSED,
    OPEN,
    MINIMIZED,
    FULLSCREEN,
    HIDDEN;

    companion object {
        val onChange = Event<WatchPage>()

        var current = CLOSED
            private set

        var previous = CLOSED
            private set

        @Export
        @JvmStatic
        fun set(state: Int) {
            previous = current
            current = entries[state]
            onChange.fire(current)
        }

        /** A new main activity has no watch page yet, and the one before can go without closing its own. */
        @Export
        @JvmStatic
        fun reset() {
            previous = CLOSED
            current = CLOSED
        }
    }
}
