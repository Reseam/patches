// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MediaViewer")

package app.reseam.reddit.media

import app.reseam.runtime.Export
import com.reddit.domain.model.Link
import com.reddit.domain.model.media.MediaContext

/** The [posts] of the community the viewer was opened from, all of them when it was opened without one. */
@Export
fun fromOpenedCommunity(posts: List<Link>, opened: MediaContext?): List<Link> {
    val communities = opened?.seedSubredditIds.orEmpty()
    return if (communities.isEmpty()) posts else posts.filter { it.subredditId in communities }
}
