// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.facebook.feed.bindings.FeedRefresh
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.FeedSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patch.skipWhen
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val disableAutomaticRefresh = patch(FacebookPatchStrings.disableAutomaticRefresh) {
    description(FacebookPatchStrings.disableAutomaticRefreshDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Home, FacebookStrings.sectionFeed, FeedSettings.keepPlace, FeedSettings.backLeavesHome))

    execute {
        appEntry { FeedRefresh.init(application) }
        returnRefresh.before { whenTrue(FeedRefresh.keepsPlace()) { returnVoid() } }
        warmStartFeedEmpty.after {
            whenFalse(capture("empty")) { whenTrue(FeedRefresh.keepsPlace()) { returnValue(int(WARM_START_SKIPPED)) } }
        }
        returnRefreshTrigger.after { whenTrue(FeedRefresh.keepsPlace()) { capture("refresh").assign(bool(false)) } }
        stalePostRerank.before { whenTrue(FeedRefresh.keepsPlace()) { returnVoid() } }
        tabDataRefresh.skipWhen { FeedRefresh.keepsPlace() }
        foregroundAutoScroll.before { whenTrue(FeedRefresh.keepsPlace()) { returnValue(staticField(noAutoScroll)) } }
        leftAppTeardown.before { whenTrue(FeedRefresh.keepsFeed()) { returnVoid() } }
        // Declining Back here lets the activity handle it, as it does once the feed is at the top.
        homeAtTopCheck.before { whenTrue(FeedRefresh.backLeavesHome()) { returnFalse() } }
    }
}

// On a scrolled Home, Back scrolls to the top and reloads.
private val homeAtTopCheck = method("homeBack") { strings("Rerank on feed refresh on back pressed at top") }
    .point { invokeVirtual { name("dispatchOnBackPressed") } }
    .next { invokeVirtual { params(); returns(Type.Boolean) } }

// Reloads Home when you come back to Facebook or to the tab.
private val returnRefresh = method("returnRefresh") { strings("warm refresh skipped: loading") }

// What the warm-start check answers when it leaves the feed alone.
private const val WARM_START_SKIPPED = 2

// Reloads a Home left alone for a few minutes; an empty Home loads whatever the setting.
private val warmStartFeedEmpty = method("warmStartRefresh") { strings("in_session_refresh_lower_bound_ms") }
    .point { invokeDirect { returns(Type.Boolean); params() } }
    .next { resultOf(Type.Boolean) }
    .captureAs("empty")

// The refresh controller's resume callback reloads when the feed says it should.
private val returnRefreshTrigger = method("returnRefreshTrigger") {
    strings("null cannot be cast to non-null type com.facebook.inject.Lazy<com.facebook.feed.environment.FeedEnvironment>")
}.point { invokeVirtual { returns(Type.Boolean); params() } }
    .next { resultOf(Type.Boolean) }
    .captureAs("refresh")

// Re-ranks the posts already loaded when they have gone stale.
private val stalePostRerank = method("stalePostRerank") { strings("maybeRefreshStalePost-REFRESH_FROM_NETWORK_AND_CLEAR_UI") }

// Forces a refresh once the tab's data is stale.
private val tabDataRefresh = method("tabDataFetch") { strings("INITIALIZATION", "AUTO_REFRESH"); hasParam(Type.Boolean) }
    .point { string("AUTO_REFRESH") }
    .next { invokeVirtual { paramCount(2); hasParam(Type.String) } }

// Scrolls a returning Home to the top.
private val foregroundAutoScroll = method("foregroundAutoScroll") {
    inClass(klass("homeScrolling") { strings("newsfeed_fragment_new_instance") })
    params(Type.Long, Type.Boolean, Type.Long, Type.Long)
}

private val noAutoScroll get() = klass(foregroundAutoScroll.returnType).enumConstant("NONE")

// Tears the feed down a while after you leave, so it loads again when you come back.
private val leftAppTeardown = method("leftAppTeardown") {
    name("run")
    calls(method("teardownLog") { strings("%s_tearDown") })
    calls(method("userInApp") { strings("AppStateManager.<get-isUserInApp>") })
}

