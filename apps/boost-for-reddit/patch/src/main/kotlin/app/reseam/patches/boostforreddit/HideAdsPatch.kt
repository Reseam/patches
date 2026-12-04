// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.boostforreddit

import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.method
import app.reseam.patches.redditclient.hideAdsFor

val hideAds = hideAdsFor(BOOST_FOR_REDDIT) {
    showAdsConfig.alwaysReturn(false)
}

private val showAdsConfig = method("showAdsConfig") {
    strings("show_ads")
    returns(Type.Boolean)
}
