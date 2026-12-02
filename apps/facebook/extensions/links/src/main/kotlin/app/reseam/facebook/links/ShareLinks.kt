// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ShareLinks")

package app.reseam.facebook.links

import android.net.Uri
import app.reseam.facebook.settings.LinkSettings
import app.reseam.runtime.Export

// mibextid and extid tag the share, sfnsn its destination, s and fs the surface it came from.
private val trackingParameters = setOf("mibextid", "extid", "sfnsn", "s", "fs", "rdid")

@Export
fun clean(link: String?): String? {
    if (link == null || !LinkSettings.cleanShareLinks.value) return link
    val uri = Uri.parse(link)
    if (uri.isOpaque || !uri.isFacebook()) return link
    val names = uri.queryParameterNames
    val kept = names.filterNot { it in trackingParameters || it == "ref" && uri.getQueryParameter(it) == "share" }
    if (kept.size == names.size) return link
    return uri.buildUpon().clearQuery().apply {
        kept.forEach { name -> uri.getQueryParameters(name).forEach { appendQueryParameter(name, it) } }
    }.build().toString()
}

@Export
fun reelLink(builder: Any?, reel: Any?, config: Any?): String? = clean(originalReelLink(builder, reel, config))

@Export
external fun originalReelLink(builder: Any?, reel: Any?, config: Any?): String?
