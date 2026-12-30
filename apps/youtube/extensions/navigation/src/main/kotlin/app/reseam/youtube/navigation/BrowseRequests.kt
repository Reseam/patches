// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("BrowseRequests")

package app.reseam.youtube.navigation

import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.decodeUrlToken

/** The field of a continuation that holds the page and its params, numbered as in [Endpoints]. */
const val CONTINUED_PAGE = 80226972

/** The page a request is for. More of a page, and some pages when refreshed, are asked for by a continuation alone. */
@Export
fun requestedPage(browseId: String?, continuation: String?): String? =
    if (browseId.isNullOrEmpty() && !continuation.isNullOrEmpty())
        Proto.fieldsOrNull(continuation.decodeUrlToken())?.bytes(CONTINUED_PAGE)?.let { Proto.string(it, Endpoints.BROWSE_ID) }
    else browseId
