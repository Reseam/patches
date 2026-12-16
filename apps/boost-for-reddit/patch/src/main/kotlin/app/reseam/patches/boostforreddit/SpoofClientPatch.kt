// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.boostforreddit

import app.reseam.boostforreddit.jraw.bindings.JrawRedirect
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.replace
import app.reseam.patches.redditclient.replaceString
import app.reseam.patches.redditclient.spoofClientFor
import app.reseam.redditclient.bindings.RedditClient

private val loginScreen = klass("com.rubenmayayo.reddit.ui.activities.LoginActivity").method("onCreate")

val spoofClient = spoofClientFor(BOOST_FOR_REDDIT, loginScreen) {
    clientId.replace { returnValue(RedditClient.clientId()) }
    clientSecret.alwaysReturn("")
    newUrl.before {
        val redirect = JrawRedirect.url(param(0))
        whenNotNull(redirect) { returnValue(redirect) }
    }
    userAgent.before { param(0).assign(RedditClient.userAgent()) }
    onUserChallenge.before { param(0).assign(JrawRedirect.challenge(param(0))) }
    // The login page watches for this address to take the authorization code.
    replaceString("http://rubenmayayo.com") { RedditClient.redirectUri() }
}

private val credentials = klass("net.dean.jraw.http.oauth.Credentials")
private val clientId = credentials.method("getClientId")
private val clientSecret = credentials.method("getClientSecret")
private val userAgent = klass("net.dean.jraw.http.UserAgent").method("<init>")
private val newUrl = klass("net.dean.jraw.util.JrawUtils").method("newUrl")
private val onUserChallenge = klass("net.dean.jraw.http.oauth.OAuthHelper").method("onUserChallenge")
