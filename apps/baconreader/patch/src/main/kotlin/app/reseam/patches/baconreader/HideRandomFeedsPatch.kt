// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.baconreader

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.skipWhen
import app.reseam.patches.redditclient.hideRandomFeedsFor

val hideRandomFeeds = hideRandomFeedsFor(BACONREADER) {
    for (feed in listOf("Random", "My Random")) {
        listFeeds.point {
            string(feed)
            then(within = 4) { invokeVirtual { name("add") } }
        }.skipWhen { bool(true) }
    }
}

private val listFeeds = klass("com.onelouder.baconreader.adapters.FeedAdapter").method("reset")
