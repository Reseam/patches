// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.feed

import app.reseam.instagram.feed.bindings.HomePostLimit
import app.reseam.instagram.settings.FeedSettings
import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val homePostLimit = patch(InstagramPatchStrings.homePostLimit) {
    description(InstagramPatchStrings.homePostLimitDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Feed, FeedSettings.homePostLimit))

    execute {
        loadOnScroll.before {
            whenTrue(limitReached()) { returnVoid() }
        }
        // Without more pages the feed ends without a loading spinner.
        hasMorePages.before {
            whenTrue(limitReached()) { returnFalse() }
        }
    }
}

private fun CodeScope.limitReached() =
    HomePostLimit.reached(thisObject.field(feed).callInterface(feed.type, "getValue", "()Ljava/lang/Object;").cast(feedPosts.owner).call(feedPosts))

private val policyCreated = method("loadMorePolicyCreated") { strings("MainFeedLoadMorePolicy") }
    .point { string("MainFeedLoadMorePolicy") }
    .next { invokeDirect { name("<init>") } }
    .callee()

private val loadMorePolicy get() = klass(policyCreated.owner)

private val loadOnScroll = method("loadOnScroll") {
    inClass(loadMorePolicy)
    params(Type.Map)
    returns(Type.Void)
}

private val hasMorePages = method("hasMorePages") {
    inClass(loadMorePolicy)
    calls { params(Type.CharSequence); returns(Type.Boolean) }
    params()
    returns(Type.Boolean)
}

private val postsRead = method("loadPage") {
    inClass(loadMorePolicy)
    params(Type.Map, Type.Boolean)
    returns(Type.Void)
}.point { invokeInterface { owner(Type.List); name("size") } }
    .previous { invokeVirtual { returns(Type.List) } }

private val feedPosts = postsRead.callee("feedPosts")

private val feed = postsRead.previous { invokeInterface { name("getValue") } }.writer(0).field("feed")
