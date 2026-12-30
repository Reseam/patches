// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.withheld

import app.reseam.bundle.jsonObject
import app.reseam.x.api.bottomCursor
import app.reseam.x.api.postEntry
import app.reseam.x.api.timelineInstructions
import org.json.JSONObject

internal object ProfileTimelineShapes {
    fun profileTimeline(userId: String, statuses: List<FxStatus>, nextCursor: String?): JSONObject {
        val posts = statuses.map { postEntry(it.id, PostShapes.tweetResults(it), sortIndex = it.id.toLong()) }
        val oldest = statuses.minOfOrNull { it.id.toLong() } ?: 1
        val cursor = nextCursor?.let { bottomCursor(it, sortIndex = oldest - 1) }
        val timeline = jsonObject(
            "id" to relayId("Timeline", userId),
            "instructions" to timelineInstructions(posts + listOfNotNull(cursor)),
        )
        return jsonObject(
            "__typename" to "User",
            "rest_id" to userId,
            "timeline_response" to jsonObject("id" to relayId("TimelineResponse", userId), "timeline" to timeline),
        )
    }
}
