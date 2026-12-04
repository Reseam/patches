// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.syncforreddit

import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.redditclient.hideAdsFor
import app.reseam.redditclient.bindings.Views

val hideAds = hideAdsFor(SYNC_FOR_REDDIT) {
    loadAds.alwaysReturn()
    // The ad slot draws a "Sponsored content" placeholder until an ad fills it.
    adSlot.after { Views.hide(thisObject) }
}

private val loadAds = method("loadAds") { strings("Ads already loaded, skipping subsequent load.") }

private val adSlot = klass("com.laurencedawson.reddit_sync.ui.views.AdWrapper").method("<init>")
