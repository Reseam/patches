// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Thumbnails")

package app.reseam.redditclient

import app.reseam.runtime.Export

// Listings escape URLs, and a post's thumbnail is now a signed preview URL with a query.
@Export
fun unescaped(url: String?): String? = url?.replace("&amp;", "&")
