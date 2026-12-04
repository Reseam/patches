// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("JrawRedirect")

package app.reseam.boostforreddit.jraw

import android.net.Uri
import app.reseam.redditclient.redirectUri
import app.reseam.runtime.Export
import java.io.IOException
import java.net.URL
import java.net.URLConnection
import java.net.URLStreamHandler

/**
 * JRAW keeps the redirect URI as a URL, and Java has no handler for an app's own scheme, so it gets one that only
 * names the address. Null for any other address.
 */
@Export
fun url(spec: String?): URL? = spec?.takeIf { it == redirectUri() }?.let { URL(null, it, NameOnly) }

/** JRAW reads the state and code of the address Reddit returns to only from an http(s) address. */
@Export
fun challenge(address: String?): String? {
    if (address == null || !address.startsWith(redirectUri())) return address
    return "https://www.reddit.com/?" + Uri.parse(address).encodedQuery
}

private object NameOnly : URLStreamHandler() {
    override fun openConnection(url: URL): URLConnection = throw IOException("$url only names a redirect")
}
