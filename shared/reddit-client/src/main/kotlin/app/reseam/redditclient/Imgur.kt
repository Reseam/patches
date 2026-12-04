// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Imgur")

package app.reseam.redditclient

import app.reseam.runtime.Export

/**
 * The id among the dash-separated parts of an imgur address, for an app that read the first part. imgur now puts
 * a title before the id, as <title>-<id>, and its ids hold no dash.
 */
@Export
fun idPart(parts: Array<String>, @Suppress("UNUSED_PARAMETER") index: Int): String = parts.last()
