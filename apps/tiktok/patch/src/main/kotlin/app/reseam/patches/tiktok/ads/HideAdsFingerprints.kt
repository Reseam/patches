// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.ads

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

internal val midFeedAd =
    klass("com.ss.android.ugc.aweme.commercialize.feed.assem.midad.MidAdResponse")
        .method("getAweme")

// Launches every request for ads inserted between a profile's videos, on opening the feed and on
// loading more. Of the class's other methods taking a list, the request it launches returns a result
// and the rest take no string.
internal val profileFeedAdFetch =
    method("profileFeedAdFetch") {
        inClass(klass("profileFeedAds") { strings("don't insert: author is empty.") })
        hasParam(Type.List)
        hasParam(Type.String)
        returns(Type.Void)
    }

// TikTok's own switch for the full-screen ad at app start, which then continues as the first post.
internal val splashAdsEnabled =
    method("splashAdsEnabled") {
        strings("ab_repo_cold_boot", "splash_ad_enable")
        returns(Type.Boolean)
    }
