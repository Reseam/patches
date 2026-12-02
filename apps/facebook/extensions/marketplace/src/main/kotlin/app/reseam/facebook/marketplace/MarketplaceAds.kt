// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MarketplaceAds")

package app.reseam.facebook.marketplace

import app.reseam.runtime.Export
import com.facebook.react.bridge.ReadableMap

private val adQueries = setOf(
    "RelayFBNetwork_MarketplaceHomeFeedAdsQueryRendererQuery",
    "RelayFBNetwork_MarketplaceHomeFeedAdsPaginationQuery",
    "RelayFBNetwork_MarketplaceHomeFeedBoostedListingAdsQuery",
    "RelayFBNetwork_MarketplaceHomeFeedBoostedListingAdsPaginationQuery",
)

private val skipFlags = listOf("shouldSkipAdRequest", "shouldSkipBoostedListingAdRequest")

// The variables are JSON inside a form body, sometimes URL-encoded.
private val skips = skipFlags.flatMap { flag ->
    listOf("\"$flag\":false" to "\"$flag\":true", "%22$flag%22%3Afalse" to "%22$flag%22%3Atrue")
}

// A null body takes the module's own "Unsupported POST data type" failure, so ads-only queries are never sent.
@Export
fun body(request: ReadableMap, body: String?): String? {
    if (body == null) return body
    if (request.getString("trackingName") in adQueries) return null
    if (skipFlags.none { it in body }) return body
    return skips.fold(body) { text, (asked, skipped) -> text.replace(asked, skipped) }
}
