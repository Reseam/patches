// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.tiktok.core.VIDEO_ITEM_PARAMS

private const val BOTTOM_BAR = "com.ss.android.ugc.feed.platform.cell.interact.bottom.bar"

// Each bar's trigger decides per video whether the bar shows.
internal val searchBarShowsForVideo =
    listOf(
            "FeedSearchBottomBarAssemTrigger",
            "FeedSearchBottomBarAssemTriggerV2",
            "FeedEcSearchBottomBarAssemTrigger",
            "AdFeedSearchBottomBarAssemTrigger",
        )
        .map { trigger ->
            method("searchBarShowsFor$trigger") {
                inClass(klass("$BOTTOM_BAR.$trigger"))
                params(VIDEO_ITEM_PARAMS)
                returns(Type.Boolean)
            }
        }
