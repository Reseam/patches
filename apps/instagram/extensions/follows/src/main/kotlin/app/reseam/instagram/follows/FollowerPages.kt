// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FollowerPages")

package app.reseam.instagram.follows

import android.content.Context
import app.reseam.instagram.refs.userId
import app.reseam.instagram.refs.username
import app.reseam.runtime.Export

private const val FOLLOWERS = "FOLLOWERS"

@Export external fun followerCount(user: Any): Int?

/** [nextPage] is null once the list has ended. */
@Export
fun pageAdded(context: Context, listType: Any?, listOwner: String?, viewer: Any?, users: List<Any>, nextPage: String?) {
    if (nextPage != null || (listType as? Enum<*>)?.name != FOLLOWERS || viewer == null || userId(viewer) != listOwner) return
    val listed = users.toList()
    val count = followerCount(viewer) ?: return
    FollowerHistories.storage.execute {
        val followers = listed.associate { checkNotNull(userId(it)) to username(it).orEmpty() }
        // The server can end a list early, and a category or a search shows only a part of it.
        if (followers.size == count) {
            FollowerHistories(context).update(checkNotNull(listOwner), username(viewer).orEmpty(), followers)
        }
    }
}
