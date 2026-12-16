// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.rifisfun

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.replace
import app.reseam.patches.redditclient.replaceString
import app.reseam.patches.redditclient.spoofClientFor
import app.reseam.redditclient.bindings.RedditClient

private const val RIF_REDIRECT_URI = "redditisfun://auth"

private val loginScreen = klass("com.andrewshu.android.reddit.login.oauth2.OAuth2Activity").method("onCreate")

val spoofClient = spoofClientFor(RIF_IS_FUN, loginScreen) {
    authorizeUri.after { returnValue(RedditClient.authorizeUri(result)) }
    tokenAuthorization.captureArgumentAs("value", 2).before { capture("value").assign(RedditClient.basicAuthorization()) }
    replaceString(RIF_REDIRECT_URI) { RedditClient.redirectUri() }
    userAgent().replace { returnValue(RedditClient.userAgent()) }
}

private val authorizeUri = method("authorizeUri") {
    strings(RIF_REDIRECT_URI, "permanent")
    returns("android.net.Uri")
}

private val tokenAuthorization = method("tokenRequestHeaders") { strings("Basic ", "fJOxVwBUyo*=f:<OoejWs:AqmIJ") }
    .point {
        invokeVirtual { params(Type.String, Type.String) }
        argument(1) { string("Authorization") }
    }
