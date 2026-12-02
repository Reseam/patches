// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.ads

import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.signatureCheck

private val PREFETCH_JOBS = listOf(
    "com.facebook.addelivery.deliveryvalidation.cachedadsvalidator.NewsFeedAdCacheSyncInitializerAppJob",
    "com.facebook.feed.ads.mlranker.MlRankerAppJob",
    "com.facebook.feed.push.adschannelbackgroundprefetch.FeedAdsChannelBackgroundPrefetchInitializerAppJob",
    "com.facebook.feed.push.adschannelemergingsurfaceprefetch.FeedAdsChannelEmergingSurfacePrefetchInitializerAppJob",
    "com.facebook.stories.features.ads.prefetch.StoryViewerAdsPrefetchAppInitializationController",
    "com.facebook.stories.features.ads.prefetch.StoryViewerAdsPrefetchController",
    "com.facebook.video.videohome.prefetching.ads.background.ReelsAdsBackgroundPrefetchAppJob",
)

val blockAdPrefetch = patch(FacebookPatchStrings.blockAdPrefetch) {
    description(FacebookPatchStrings.blockAdPrefetchDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)

    execute {
        PREFETCH_JOBS.forEach { job ->
            methods("prefetchJob") {
                inClass(klass(job))
                params()
                returns(Type.Void)
                custom { name != "<init>" }
            }.forEach { alwaysReturn() }
        }
        storyAdPrefetchEnabled.alwaysReturn(false)
    }
}

private val storyAdPrefetchEnabled = method("storyAdPrefetchEnabled") {
    inClass(klass("com.facebook.stories.features.ads.prefetch.StoryViewerAdsPrefetchController"))
    params()
    returns(Type.Boolean)
}
