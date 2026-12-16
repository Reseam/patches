// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.syncforreddit

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.replace
import app.reseam.patches.redditclient.spoofClientFor
import app.reseam.patches.redditclient.useCurrentTokenEndpoint
import app.reseam.redditclient.bindings.RedditClient

private val loginScreen = method("loginScreen") { strings("eu_cookie_v2=3;path=/", "CustomInterface") }

val spoofClient = spoofClientFor(SYNC_FOR_REDDIT, loginScreen) {
    authorizeUrl.after { returnValue(RedditClient.authorizeUrl(result)) }
    redirectUri.replace { returnValue(RedditClient.redirectUri()) }
    basicAuthorization.replace { returnValue(RedditClient.basicAuthorization()) }
    userAgent.replace { returnValue(RedditClient.userAgent()) }
    useCurrentTokenEndpoint()
}

private val authorizeUrl = method("authorizeUrl") {
    strings("https://ssl.reddit.com/api/v1/authorize.compact?client_id=Q43fSpTe8LckEg&response_type=code&state=")
}

private val redirectUri = method("redirectUri") {
    strings("http://redditsync/auth")
    returns(Type.String)
}

private val basicAuthorization = method("basicAuthorization") {
    strings("Basic ")
    stringsStartingWith("UTQzZlNwVGU4TGNrRWc6")
}

private val userAgent = method("userAgent") {
    stringsStartingWith("android:com.laurencedawson.reddit_sync:")
    returns(Type.String)
}
