// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ShareLinks")

package app.reseam.redditclient

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.reseam.bundle.Logger
import app.reseam.bundle.openHttp
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import java.io.IOException
import java.util.concurrent.Executors

private val shareLink = Regex("/r/[^/]+/s/[^/]+/?")
private val newCommentPath = Regex("/comments/([^/]+)/comment/([^/]+)/?")
private val resolver = Executors.newSingleThreadExecutor()

@Export external fun openLink(context: Context, url: String)

@Export
fun isShareLink(url: String?): Boolean {
    val uri = url?.let(Uri::parse) ?: return false
    return uri.host?.endsWith("reddit.com") == true && uri.path?.matches(shareLink) == true
}

@Export
fun openResolved(context: Context, url: String) {
    resolver.execute {
        val target = try {
            resolve(url)
        } catch (e: IOException) {
            Logger.warn(e) { "Could not resolve $url" }
            url
        }
        postToMainThread { openLink(context, target) }
    }
}

@Export
fun openShareLink(context: Context, intent: Intent?): Boolean {
    val url = intent?.dataString?.takeIf(::isShareLink) ?: return false
    openResolved(context, url)
    return true
}

@Export
fun replaceWithShareLink(activity: Activity): Boolean =
    openShareLink(activity, activity.intent).also { if (it) activity.finish() }

@Export
fun activityIntent(context: Context, url: String, activity: String): Intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(url)).setClassName(context, activity)

/** [context] may already be finishing. */
@Export
fun openActivity(context: Context, url: String, activity: String) {
    val intent = activityIntent(context, url, activity).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.applicationContext.startActivity(intent)
}

private fun resolve(url: String): String =
    openHttp(url) {
        instanceFollowRedirects = false
        requestMethod = "HEAD"
        setRequestProperty("User-Agent", userAgent())
        val location = getHeaderField("Location") ?: throw IOException("$url answered $responseCode without a redirect")
        permalink(Uri.parse(location))
    }

private fun permalink(location: Uri): String {
    val path = location.path.orEmpty().replace(newCommentPath, "/comments/$1/_/$2/")
    return location.buildUpon().path(path).clearQuery().fragment(null).build().toString()
}
