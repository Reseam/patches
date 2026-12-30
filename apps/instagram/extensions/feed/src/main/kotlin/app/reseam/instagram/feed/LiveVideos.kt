// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LiveVideos")

package app.reseam.instagram.feed

import app.reseam.instagram.refs.mediaType
import app.reseam.instagram.refs.reelMedia
import app.reseam.runtime.Export

private const val LIVE = 7

@Export external fun homePost(item: Any?): Any?

@Export
fun isLive(item: Any?): Boolean = isLiveMedia(homePost(item))

/** Keeps one item of a page of lives, since Instagram loads the next page while the user swipes. */
@Export
fun withoutLives(items: List<Any?>): List<Any?> = items.filterNot { isLiveMedia(reelMedia(it)) }.ifEmpty { items.take(1) }

private fun isLiveMedia(media: Any?) = media != null && mediaType(media)?.toInt() == LIVE
