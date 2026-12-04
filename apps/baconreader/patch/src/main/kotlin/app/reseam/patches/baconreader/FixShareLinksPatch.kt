// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.baconreader

import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.redditclient.fixShareLinksFor
import app.reseam.patches.redditclient.openLinksIn
import app.reseam.redditclient.bindings.ShareLinks

private const val LINK_DISPATCHER = "com.onelouder.baconreader.LinkDispatcher"

val fixShareLinks = fixShareLinksFor(BACONREADER, spoofClient) {
    openLinksIn(LINK_DISPATCHER)
    dispatch.before {
        whenTrue(ShareLinks.openShareLink(thisObject, param(0))) { returnTrue() }
    }
    linkIntent.before {
        val url = thisObject.field(linkUrl)
        whenTrue(ShareLinks.isShareLink(url)) {
            returnValue(ShareLinks.activityIntent(thisObject.field(linkContext), url, string(LINK_DISPATCHER)))
        }
    }
}

private val dispatch = klass(LINK_DISPATCHER).method("processing")

private val linkProcessor = klass("com.onelouder.baconreader.LinkProcessor")
private val linkIntent = linkProcessor.method("getIntent") { params() }
private val linkUrl = linkProcessor.field("url")
private val linkContext = linkProcessor.field("context")
