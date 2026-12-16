// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")
@file:JvmName("OldestPosts")

package app.reseam.tiktok.profile

import android.net.Uri
import app.reseam.runtime.Export
import com.ss.android.ugc.aweme.feed.model.Aweme
import com.ss.android.ugc.aweme.feed.model.FeedItemList
import com.ss.android.ugc.aweme.services.ProfileDependentComponentImpl

private const val POSTS_PATH = "/aweme/v1/aweme/post/"
private const val LATEST_SORT = 0
private const val PAGE_SIZE = 30
private const val SECOND = 1_000L
private const val MINUTE = 60 * SECOND
private const val MONTH = 30 * 24 * 60 * MINUTE
private const val MAX_REQUESTS = 16

// January 2014, before the first musical.ly posts, so every profile's first post comes later.
private const val FIRST_POSTS = 1_388_534_400_000L

/**
 * The page of posts a profile sorted by Oldest shows for [url], or null for any other request.
 *
 * TikTok's server has no oldest-first list, so the pages come from the Latest list, which lists the
 * posts made before a time. A page is the posts made between the end of the previous page and a
 * later time, oldest first, and that time is searched so the Latest list holds all of them.
 */
@Export
fun page(client: ProfileDependentComponentImpl?, url: String?, type: Class<*>?): Any? {
    if (client == null || url == null) return null

    val uri = Uri.parse(url)
    if (uri.path?.endsWith(POSTS_PATH) != true) return null
    if (uri.getQueryParameter("sort_type") != OLDEST_SORT.toString()) return null

    val cursor = uri.getQueryParameter("max_cursor")?.toLongOrNull() ?: return null

    // The overload without request options, which the patch leaves unhooked.
    val postsBefore = { time: Long ->
        client.apiExecuteGetJSONObject(pageUrl(uri, time), type, null, false, null, null) as? FeedItemList
    }

    return runCatching { pageAfter(if (cursor == 0L) FIRST_POSTS else cursor, postsBefore) }.getOrNull()
}

// The posts made after [after], oldest first. The window's end moves out while the window holds few
// posts, then back halfway toward the last end whose window the Latest list held in full.
private fun pageAfter(after: Long, postsBefore: (Long) -> FeedItemList?): FeedItemList? {
    val latest = windowEnd(System.currentTimeMillis())
    var held = after
    var heldPage: FeedItemList? = null
    var tooFar: Long? = null
    var end = minOf(windowEnd(after + MONTH), latest)

    for (request in 1..MAX_REQUESTS) {
        val page = postsBefore(end) ?: return null

        val posts = page.items.orEmpty().map { it as Aweme }.filter { it.createTime * SECOND in after + 1..end }
        if (posts.isNotEmpty() && posts.size == page.items.size && page.hasMore != 0) {
            tooFar = end
        } else {
            held = end
            heldPage = page.apply { items = ArrayList<Any>(posts.sortedBy { it.createTime }) }
            if (posts.size >= PAGE_SIZE / 3 || end >= latest) break
        }

        val limit = tooFar
        if (limit != null && limit - held < MINUTE) break

        end = minOf(windowEnd(if (limit == null) after + (end - after) * 4 else held + (limit - held) / 2), latest)
    }

    return heldPage?.continuedAfter(held, more = held < latest)
}

// A time inside a second, so no post is made exactly at a window's end.
private fun windowEnd(time: Long) = time / SECOND * SECOND + SECOND / 2

private fun FeedItemList.continuedAfter(time: Long, more: Boolean) = apply {
    maxCursor = time
    hasMore = if (more) 1 else 0
}

// The Latest request for posts made before [before], without the post TikTok would center on.
private fun pageUrl(uri: Uri, before: Long): String {
    val page = uri.buildUpon().clearQuery()

    for (name in uri.queryParameterNames) {
        val value =
            when (name) {
                "locate_item_id" -> continue
                "max_cursor" -> before.toString()
                "count" -> PAGE_SIZE.toString()
                "sort_type" -> LATEST_SORT.toString()
                else -> uri.getQueryParameter(name)
            }

        page.appendQueryParameter(name, value)
    }

    return page.build().toString()
}
