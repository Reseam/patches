// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.bundle.jsonObject
import app.reseam.x.api.GraphqlResponse
import app.reseam.x.api.GraphqlRewriter
import app.reseam.x.api.RemoteLookup
import app.reseam.x.api.Stage
import app.reseam.x.api.fetchPosts
import app.reseam.x.api.timelineTweet
import app.reseam.x.settings.TimelineSettings
import org.json.JSONObject

/** Puts the post a reply answers above it in Home and lists, where X often shows the reply alone. */
internal object LoneReplies : GraphqlRewriter {
    private val TIMELINES = setOf("HomeTimeline", "HomeTimelineLatest", "TimelineByIdQuery")
    private val replyParents = RemoteLookup("Replied post", fetch = ::fetchPosts)

    override val isEnabled: Boolean
        get() = TimelineSettings.showRepliedPosts.value

    override val stage get() = Stage.Fill

    override fun rewrite(response: GraphqlResponse): Boolean {
        if (response.operation !in TIMELINES || "\"reply_to_results\":{" !in response.body) return false
        val replies = response.json.timelineEntries().filter { it.parentId != null }.toList()
        val posts = replyParents.get(replies.mapNotNull { it.parentId }.toSet())
        return replies.map { reply -> posts[reply.parentId]?.let { reply.placeUnder(it) } != null }.any { it }
    }

    private val JSONObject.parentId: String?
        get() = TimelineEntry(this).post?.takeIf { it.shown === it }?.repliesTo

    private fun JSONObject.placeUnder(parent: JSONObject) {
        val conversation = "home-conversation-${getString("entry_id")}"
        val reply = getJSONObject("content").getJSONObject("content")
        put("entry_id", conversation)
        put(
            "content",
            jsonObject(
                "__typename" to "TimelineTimelineModule",
                "display_type" to CONVERSATION,
                "items" to listOf(timelineTweet(parent), reply).mapIndexed { index, post ->
                    jsonObject("entry_id" to "$conversation-tweet-$index", "item" to jsonObject("content" to post))
                },
            ),
        )
    }
}
