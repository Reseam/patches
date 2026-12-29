// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.api.GraphqlResponse
import app.reseam.x.api.GraphqlRewriter

internal val PROFILE_TIMELINES = listOf("UserProfile", "UserWithProfile")

// Someone's own page, or a list the user made, shows everything in it.
private val COMPLETE_TIMELINES = PROFILE_TIMELINES + listOf("Bookmark", "Viewer", "EditHistory")

/** Leaves posts and accounts out of timelines, except the post a conversation opens on. */
internal abstract class EntryFilter : GraphqlRewriter {
    /** Whether [body] can hold anything to hide, so the other responses are not parsed. */
    protected abstract fun mayHide(body: String): Boolean

    protected open fun hides(post: TimelinePost): Boolean = false

    protected open fun hides(post: TimelinePost, response: GraphqlResponse): Boolean = hides(post)

    protected open fun hides(account: TimelineAccount): Boolean = false

    protected open fun appliesTo(operation: String): Boolean = COMPLETE_TIMELINES.none(operation::startsWith)

    override fun rewrite(response: GraphqlResponse): Boolean {
        if (!appliesTo(response.operation) || !mayHide(response.body)) return false
        val opened = response.variables?.optString("postId").orEmpty()
        return response.json.removeTimelineEntries { entry ->
            entry.post?.shown?.let { it.id != opened && hides(it, response) } == true || entry.account?.let(::hides) == true
        }
    }
}
