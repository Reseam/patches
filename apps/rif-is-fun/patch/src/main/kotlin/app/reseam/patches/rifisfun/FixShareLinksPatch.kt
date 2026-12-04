// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.rifisfun

import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patches.redditclient.fixShareLinksFor
import app.reseam.patches.redditclient.openLinksIn
import app.reseam.redditclient.bindings.ShareLinks

private const val MAIN_ACTIVITY = "com.andrewshu.android.reddit.MainActivity"

val fixShareLinks = fixShareLinksFor(RIF_IS_FUN, spoofClient) {
    openLinksIn(MAIN_ACTIVITY)
    openIntentLink.before {
        whenTrue(ShareLinks.replaceWithShareLink(thisObject)) { returnVoid() }
    }
}

private val openIntentLink = method("openIntentLink") { strings("unexpected reddit url type ") }
