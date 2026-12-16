// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.baconreader

import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.replace
import app.reseam.patches.redditclient.replaceString
import app.reseam.patches.redditclient.spoofClientFor
import app.reseam.patches.redditclient.useCurrentTokenEndpoint
import app.reseam.redditclient.bindings.RedditClient

private val loginScreen = klass("com.onelouder.baconreader.OAuthActivity").method("onCreate")

val spoofClient = spoofClientFor(BACONREADER, loginScreen) {
    authorizeUrl.after { returnValue(RedditClient.authorizeUrl(result)) }
    replaceString("http://baconreader.com/auth") { RedditClient.redirectUri() }
    // The token request signs in with BaconReader's client ID and secret; an installed app has no secret.
    replaceString("zACVn0dSFGdWqQ") { RedditClient.clientId() }
    replaceString("kDm2tYpu9DqyWFFyPlNcXGEni4k") { string("") }
    userAgent.replace { returnValue(RedditClient.userAgent()) }
    useCurrentTokenEndpoint()
}

private val authorizeUrl = klass("com.onelouder.baconreader.reddit.RedditOAuth").method("getAuthorizeUrl")

private val userAgent = klass("com.onelouder.baconreader.connectivity.RestClient").method("getUserAgent")
