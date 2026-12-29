// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ExternalLinks")

package app.reseam.meta

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.reseam.runtime.Export
import java.util.Locale

private val linkShims = listOf("l.facebook.com", "lm.facebook.com", "l.messenger.com", "l.instagram.com", "l.threads.com", "l.threads.net")
private val trackingParameters = listOf("fbclid")
// Checkout, login, Bloks forms and chat links need the in-app browser's JS bridge or the app itself.
private val inAppDomains = listOf("facebook.com", "fb.com", "fb.me", "fb.watch", "meta.com", "messenger.com", "m.me", "instagram.com")
private val webSchemes = listOf("http", "https")
private val ownDomains = mutableListOf<String>()

/** Keeps pages on [domain] in this app, where the user is signed in. */
@Export
fun keepInApp(domain: String) {
    ownDomains += domain
}

@Export
fun open(context: Context, intent: Intent?): Boolean = open(context, intent?.data)

@Export(name = "openUrl")
fun open(context: Context, url: String?): Boolean = open(context, url?.let(Uri::parse))

private fun open(context: Context, link: Uri?): Boolean {
    val uri = external(link) ?: return false
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

@Export
fun leaveBrowser(browser: Activity, intent: Intent?): Boolean {
    if (!open(browser, intent)) return false
    browser.finish()
    return true
}

private fun external(uri: Uri?): Uri? {
    if (uri == null || webSchemes.none { it.equals(uri.scheme, ignoreCase = true) }) return null
    val host = uri.host?.lowercase(Locale.ROOT) ?: return null
    if (host in linkShims) return external(uri.getQueryParameter("u")?.let(Uri::parse))
    if ((inAppDomains + ownDomains).any { host == it || host.endsWith(".$it") }) return null
    return withoutTracking(uri)
}

private fun withoutTracking(uri: Uri): Uri {
    val kept = uri.queryParameterNames.filterNot { it in trackingParameters }
    if (kept.size == uri.queryParameterNames.size) return uri
    return uri.buildUpon().clearQuery().apply {
        kept.forEach { name -> uri.getQueryParameters(name).forEach { appendQueryParameter(name, it) } }
    }.build()
}
