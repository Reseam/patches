// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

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
private const val ENOUGH_POSTS = 10
private const val MAX_REQUESTS = 16

private const val SECOND = 1_000L
private const val MINUTE = 60 * SECOND
private const val MONTH = 30 * 24 * 60 * MINUTE

// January 2014, before the first musical.ly posts.
private const val FIRST_POSTS = 1_388_534_400_000L

/**
 * The page of a profile sorted by Oldest that [url] asks for, or null for any other request.
 *
 * TikTok's server only lists the posts made before a given time, newest first. A page is therefore
 * every post in a window after the previous page, with the window's end searched for.
 */
@Export
fun page(client: ProfileDependentComponentImpl, url: String, type: Class<*>?): Any? {
    val uri = Uri.parse(url)
    if (uri.path?.endsWith(POSTS_PATH) != true) return null
    if (uri.getQueryParameter("sort_type") != OLDEST_SORT.toString()) return null
    val cursor = uri.getQueryParameter("max_cursor")?.toLongOrNull() ?: return null
    return pageAfter(if (cursor == 0L) FIRST_POSTS else cursor) { time ->
        client.apiExecuteGetJSONObject(latestUrl(uri, time), type, null, false, null, null)
            as? FeedItemList
    }
}

/** Searches for a window after [start] with enough posts that the server lists in full. */
private fun pageAfter(start: Long, postsBefore: (Long) -> FeedItemList?): FeedItemList? {
    val now = betweenPosts(System.currentTimeMillis())
    var end = minOf(betweenPosts(start + MONTH), now)
    var complete: Window? = null
    var cutShort: Window? = null

    repeat(MAX_REQUESTS) {
        val window = Window(start, end, postsBefore(end) ?: return null)
        if (window.isCutShort) cutShort = window else complete = window
        val next = nextEnd(start, now, complete, cutShort) ?: return complete?.toPage(now)
        end = minOf(betweenPosts(next), now)
    }
    return complete?.toPage(now)
}

/**
 * Widens the window while it holds few posts, and halves it back once the server cuts it short.
 * Null ends the search.
 */
private fun nextEnd(start: Long, now: Long, complete: Window?, cutShort: Window?): Long? {
    val listed = complete?.end ?: start
    return when {
        listed >= now || complete != null && complete.posts.size >= ENOUGH_POSTS -> null
        cutShort == null -> start + (listed - start) * 4
        cutShort.end - listed < MINUTE -> null
        else -> (listed + cutShort.end) / 2
    }
}

/** The posts between [start] and [end] among the [latest] ones before [end]. */
private class Window(start: Long, val end: Long, private val latest: FeedItemList) {
    private val all = latest.items.orEmpty().map { it as Aweme }

    val posts = all.filter { it.createTime * SECOND in start + 1..end }

    val isCutShort = all.isNotEmpty() && posts.size == all.size && latest.hasMore != 0

    fun toPage(now: Long) =
        latest.apply {
            items = ArrayList<Any>(posts.sortedBy { it.createTime })
            maxCursor = end
            hasMore = if (end < now) 1 else 0
        }
}

// Posts are dated in whole seconds, so none falls exactly on a window's end.
private fun betweenPosts(time: Long) = time / SECOND * SECOND + SECOND / 2

private fun latestUrl(uri: Uri, before: Long): String {
    val changes =
        mapOf(
            "max_cursor" to before.toString(),
            "count" to PAGE_SIZE.toString(),
            "sort_type" to LATEST_SORT.toString(),
        )
    // locate_item_id would center the page on a post.
    val names = uri.queryParameterNames - "locate_item_id"
    return names
        .fold(uri.buildUpon().clearQuery()) { url, name ->
            url.appendQueryParameter(name, changes[name] ?: uri.getQueryParameter(name))
        }
        .build()
        .toString()
}
