// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.api.GraphqlResponse
import app.reseam.x.api.GraphqlRewriter
import app.reseam.x.settings.TimelineSettings
import java.util.concurrent.ConcurrentHashMap

/** Keeps muted words out of a quote inside a quote, which X loads by itself after the timeline. */
internal object NestedQuoteFilter : GraphqlRewriter {
    private val requested: MutableSet<String> = ConcurrentHashMap.newKeySet()

    override val isEnabled: Boolean
        get() = TimelineSettings.hideMutedWords.value

    fun expect(postId: Long) {
        requested += postId.toString()
    }

    override fun rewrite(response: GraphqlResponse): Boolean {
        if (response.operation != "GetPostById" || !requested.remove(response.variables?.optString("rest_id"))) return false
        val results = response.json.optJSONObject("data")?.optJSONObject("tweet_result_by_rest_id") ?: return false
        val post = results.optJSONObject("result")?.let(::TimelinePost)?.shown ?: return false
        return MutedWordFilter.mutes(post, post.textsWithAuthor, response) && results.remove("result") != null
    }
}
