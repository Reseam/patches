// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.withheld

import app.reseam.bundle.jsonObject
import org.json.JSONObject

internal object PostShapes {
    fun tweet(status: FxStatus): JSONObject = tweet(status, embedQuote = true)

    // X embeds one level of quote; a quote inside a quoted post only names its id.
    private fun tweet(status: FxStatus, embedQuote: Boolean): JSONObject =
        jsonObject(
            "__typename" to "Tweet",
            "rest_id" to status.id,
            "id" to relayId("Tweet", status.id),
            "core" to jsonObject("user_results" to ProfileShapes.userResults(status.author)),
            "counts" to counts(status),
            "details" to details(status),
            "legacy" to legacy(status),
            "views" to jsonObject("count" to status.views.toString()),
            "edit_control" to editControl(status.id),
            "perspective" to flags(listOf("favorited", "retweeted", "bookmarked")),
            "is_translatable" to false,
            "conversation_muted" to false,
            "mention_entities" to status.facets(FacetType.Mention).filter { it.id.isNotEmpty() }.map(::mention),
            "url_entities" to status.facets(FacetType.Url).map(::urlEntity),
            "media_entities" to MediaShapes.mediaEntities(status),
            "quoted_tweet_results" to status.quote?.let { quotedTweet(it, embedQuote) },
            "reply_to_results" to status.replyTo?.let { restId(it.statusId) },
            "reply_to_user_results" to replyUser(status)?.let { jsonObject("result" to it) },
        )

    private fun quotedTweet(quote: FxStatus, embed: Boolean): JSONObject =
        if (embed) tweetResults(quote, embedQuote = false) else restId(quote.id)

    fun tweetResults(status: FxStatus, embedQuote: Boolean = true): JSONObject =
        jsonObject(
            "id" to relayId("TweetResults", status.id),
            "rest_id" to status.id,
            "result" to tweet(status, embedQuote),
        )

    private fun counts(status: FxStatus): JSONObject =
        jsonObject(
            "bookmark_count" to status.bookmarks,
            "favorite_count" to status.likes,
            "quote_count" to status.quotes,
            "reply_count" to status.replies,
            "retweet_count" to status.reposts,
        )

    private fun details(status: FxStatus): JSONObject =
        jsonObject(
            *text(status),
            "hashtag_entities" to status.facets(FacetType.Hashtag).map(::tag),
            "cashtag_entities" to status.facets(FacetType.Cashtag).map(::tag),
            "smarttags" to emptyList<JSONObject>(),
            "timestamp_entities" to emptyList<JSONObject>(),
        )

    private fun legacy(status: FxStatus): JSONObject =
        jsonObject(
            *text(status),
            "lang" to status.lang,
            "possibly_sensitive" to status.possiblySensitive,
            "created_at" to status.createdAt,
            "quoted_status_permalink" to status.quote?.let { jsonObject("url" to it.url, "expanded" to it.url) },
        )

    private fun text(status: FxStatus): Array<Pair<String, Any>> =
        arrayOf(
            "created_at_ms" to status.createdAtMs,
            "full_text" to status.text,
            "display_text_range" to listOf(status.displayStart, status.displayEnd),
        )

    private fun editControl(id: String): JSONObject =
        jsonObject(
            "__typename" to "EditControlInitial",
            "edit_tweet_ids" to listOf(id),
            "editable_until_msecs" to "0",
            "edits_remaining" to "0",
            "is_edit_eligible" to false,
        )

    private fun tag(facet: FxFacet): JSONObject = jsonObject("indices" to facet.indices, "text" to facet.original)

    private fun mention(facet: FxFacet): JSONObject =
        jsonObject(
            "id_str" to facet.id,
            "indices" to facet.indices,
            "name" to facet.original,
            "screen_name" to facet.original,
        )

    private fun urlEntity(facet: FxFacet): JSONObject =
        jsonObject(
            "url" to facet.original,
            "expanded_url" to facet.replacement,
            "display_url" to facet.display.ifEmpty { facet.replacement },
            "indices" to facet.indices,
        )

    private fun replyUser(status: FxStatus): JSONObject? {
        val screenName = status.replyTo?.screenName ?: return null
        val id =
            if (screenName.equals(status.author.screenName, ignoreCase = true)) status.author.id
            else status.facets(FacetType.Mention).firstOrNull { it.original.equals(screenName, ignoreCase = true) }?.id
        return id?.takeIf { it.isNotEmpty() }?.let {
            jsonObject("__typename" to "User", "rest_id" to it, "core" to jsonObject("screen_name" to screenName))
        }
    }
}
