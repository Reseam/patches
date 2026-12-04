// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.baconreader

import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.redditclient.hideAdsFor

val hideAds = hideAdsFor(BACONREADER) {
    showAds.alwaysReturn(false)
    // The ad SDK asks the app separately.
    adSdkEnabled.alwaysReturn(false)
}

private val showAds = klass("com.onelouder.baconreader.ads.baconads.AdHelper").method("showAds")

private val adSdkEnabled = klass("com.onelouder.baconreader.dagger.BaconReaderAdsModule\$1")
    .method("isAdsEnable") { params(Type.Context) }
