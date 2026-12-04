// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.rifisfun

import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.replace
import app.reseam.patch.skipWhen
import app.reseam.patches.redditclient.fixRedgifsFor
import app.reseam.redditclient.bindings.Redgifs

private const val REDGIFS_SIGN_IN = "https://api.redgifs.com/v2/oauth/client"
private const val REDDIT_VIDEO = "com.andrewshu.android.reddit.things.objects.ThreadMediaRedditVideo"

val fixRedgifs = fixRedgifsFor(RIF_IS_FUN) {
    // Redgifs binds its token to the user agent that asked for it, so it is asked for with RIF's own.
    redgifsToken.replace { returnValue(Redgifs.anonymousToken(call(userAgent()))) }
    // Registered, Reddit's preview copy plays instead of Redgifs' own video, and it has no sound.
    registerRedditVideo.captureArgumentAs("link", 1).skipWhen { Redgifs.isRedgifsLink(capture("link")) }
    // RIF's Redgifs player says its videos have no sound, from when Redgifs served GIFs, and turns audio off.
    redgifsHasAudio.alwaysReturn(true)
    certificatePins.forEach {
        captureArgumentAs("host", 1).captureArgumentAs("pins", 2).before {
            capture("pins").assign(Redgifs.certificatePins(capture("host"), capture("pins")))
        }
    }
}

private val redgifsSignIn = method("redgifsSignIn") { strings(REDGIFS_SIGN_IN) }

private val redgifsToken = method("redgifsToken") {
    calls(redgifsSignIn)
    params()
    returns(Type.String)
}

private val registerRedditVideo = method("registerRedditVideo") {
    inClass(klass("com.andrewshu.android.reddit.things.objects.ThreadThing"))
    calls { params(Type.String, REDDIT_VIDEO) }
}.point { invokeVirtual { params(Type.String, REDDIT_VIDEO) } }

private val certificatePins = method("certificatePinner") { strings("pckobdkrr:2wbpl") }
    .points("pins") { invokeVirtual { params(Type.String, "[Ljava/lang/String;") } }

private val redgifsHost = klass("redgifsHost") {
    strings("com.andrewshu.android.reddit.KEY_GIF_ITEM", "https://redgifs.com/watch/")
}

private val redgifsHasAudio = method("redgifsHasAudio") {
    inClass(redgifsHost)
    params()
    returns(Type.Boolean)
    custom { instructionCount == 2 }
}
