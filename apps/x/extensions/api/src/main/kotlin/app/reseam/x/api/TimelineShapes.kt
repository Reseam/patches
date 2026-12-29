// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.api

import app.reseam.bundle.jsonObject
import org.json.JSONObject

fun timelineInstructions(entries: List<JSONObject>): List<JSONObject> =
    listOf(jsonObject("__typename" to "TimelineAddEntries", "entries" to entries))

fun timelineTweet(tweetResults: JSONObject): JSONObject =
    jsonObject("__typename" to "TimelineTweet", "tweet_display_type" to "Tweet", "tweet_results" to tweetResults)

fun postEntry(id: String, tweetResults: JSONObject, sortIndex: Long): JSONObject =
    timelineEntry(
        "tweet-$id",
        sortIndex,
        jsonObject(
            "__typename" to "TimelineTimelineItem",
            "client_event_info" to jsonObject("component" to "organic_tweets", "element" to "tweet"),
            "content" to timelineTweet(tweetResults),
        ),
    )

fun bottomCursor(cursor: String, sortIndex: Long): JSONObject =
    timelineEntry(
        "cursor-bottom-$sortIndex",
        sortIndex,
        jsonObject("__typename" to "TimelineTimelineCursor", "cursor_type" to "Bottom", "value" to cursor),
    )

private fun timelineEntry(id: String, sortIndex: Long, content: JSONObject): JSONObject =
    jsonObject("entry_id" to id, "sort_index" to sortIndex.toString(), "content" to content)
