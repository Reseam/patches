// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.links

import app.reseam.facebook.links.bindings.ShareLinks
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.LinkSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FB_USER_SESSION
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.GRAPHQL_STORY
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.forwardedParams
import app.reseam.patches.facebook.core.signatureCheck

val cleanShareLinks = patch(FacebookPatchStrings.cleanShareLinks) {
    description(FacebookPatchStrings.cleanShareLinksDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Sharing, FacebookStrings.sectionLinks, LinkSettings.cleanShareLinks))

    execute {
        listOf(shareTracker, destinationTag, storyShareTag, liveShareLink, postSurfaceTag).forEach {
            it.after { returnValue(ShareLinks.clean(result)) }
        }
        inlineSurfaceTag.captureAs("link").after { capture("link").assign(ShareLinks.clean(capture("link"))) }
        ShareLinks.originalReelLink.implement {
            returnValue(param(0).cast(reelSurfaceTag.owner).call(reelSurfaceTag, *forwardedParams(reelSurfaceTag, first = 1)))
        }
        bytecode.redirectCalls(reelSurfaceTag.ref, ShareLinks.reelLink)
        gate(LinkSettings.cleanShareLinks) {
            wrappedPostLink.after { capture("link").assign(nullObject) }
        }
    }
}

// Every share and Copy link asks it for the link to hand out; it adds mibextid.
private val shareTracker = method("shareTracker") {
    inClass(klass("shareTracking") { strings("fb4a_three_dot_menu_copy_link") })
    hasParam(FB_USER_SESSION)
    hasParam(Type.Boolean)
    returns(Type.String)
}

private val destinationTag = method("destinationTag") {
    strings("sfnsn")
    params(Type.String, Type.String)
    returns(Type.String)
}

private val storyShareTag = method("storyShareTag") {
    strings("ref", "share")
    hasParam(GRAPHQL_STORY)
    returns(Type.String)
}

private val liveShareLink = method("liveShareLink") {
    inClass(klass("com.facebook.facecast.display.sharedialog.utils.LiveStreamingShareDialogModel"))
    strings("sfnsn")
    returns(Type.String)
}

// Copy link on posts and Reels adds s and fs after the tracker has answered.
private val postSurfaceTag = method("postSurfaceTag") {
    strings("extended_send_button_sharing")
    hasParam(FB_USER_SESSION)
}

// A wide local shares a register with its first parameter, so it takes no code: its callers are redirected.
private val reelSurfaceTag = method("reelSurfaceTag") {
    strings("s", "fs")
    returns(Type.String)
    paramCount(2)
}

private val inlineSurfaceTag = method("inlineSurfaceTag") {
    strings("events_share_sheet_group_tapped")
    returns(Type.Void)
}.point { string("fs") }
    .next { invokeVirtual { name("toString") } }
    .next { resultOf(Type.String) }

// The /share/ links Facebook fetched for posts, each made for one share so it leads back to you.
private val wrappedLinkRead = method("wrappedLinkRead") {
    inClass(klass("linkSharing") { strings("on_link_sharing_generation_start") })
    params(Type.String, Type.String)
    returns(Type.String)
}

// A shared post's link: the /share/ link kept for it, or the post's own address when none is kept.
private val wrappedPostLink = method("sharedPostLink") {
    hasParam(FB_USER_SESSION)
    paramCount(2)
    returns(Type.String)
    calls(wrappedLinkRead)
}.point { calls(wrappedLinkRead) }
    .next { resultOf(Type.String) }
    .captureAs("link")

