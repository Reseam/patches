// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PostsById")

package app.reseam.x.api

import app.reseam.bundle.jsonObject
import app.reseam.bundle.objects
import app.reseam.runtime.Export
import org.json.JSONArray
import org.json.JSONObject

private val READABLE = setOf("Tweet", "TweetWithVisibilityResults")

@Export external fun postsQueryId(): String

/** The results of the posts with these [ids], without those the user may not read. Blocks the calling thread. */
fun fetchPosts(ids: List<String>): Map<String, JSONObject> {
    val answer = fetch("/graphql/${postsQueryId()}/GetPostsByIds", "variables" to jsonObject("rest_ids" to JSONArray(ids)).toString())
    return answer.getJSONObject("data").getJSONArray("tweet_results_by_rest_ids").objects()
        .filter { it.optJSONObject("result")?.optString("__typename") in READABLE }
        .associateBy { it.getString("rest_id") }
}

/** The post itself, which visibility results wrap. */
val JSONObject.unwrappedPost: JSONObject get() = optJSONObject("tweet") ?: this
