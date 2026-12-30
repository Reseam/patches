// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.bundle.jsonObject
import app.reseam.bundle.objects
import app.reseam.x.api.GraphqlResponse
import app.reseam.x.api.GraphqlRewriter
import app.reseam.x.api.Stage
import app.reseam.x.settings.TimelineSettings
import org.json.JSONArray
import org.json.JSONObject

/** Shows a post's photos as the link X hides at the end of its text. */
internal object PhotoLinks : GraphqlRewriter {
    private val MEDIA_TIMELINES = PROFILE_MEDIA_TIMELINES + "CommunityMediaTimelineQuery"
    private const val FULL_SCREEN_VIEWER = "Immersive"
    private const val MEDIA_SEARCH = "Media"

    override val isEnabled: Boolean
        get() = TimelineSettings.showPhotosAsLinks.value

    override val stage get() = Stage.Change

    override fun rewrite(response: GraphqlResponse): Boolean {
        if (response.operation in MEDIA_TIMELINES || response.operation.startsWith(FULL_SCREEN_VIEWER)) return false
        if (response.variables?.optString("timeline_type") == MEDIA_SEARCH) return false
        val opened = response.variables?.optString("postId").orEmpty()
        return response.json.timelinePosts().filter { it.id != opened }.toList()
            .flatMap { listOfNotNull(it, it.quoted) }.map { it.linkPhotos() }.any { it }
    }
}

private fun TimelinePost.linkPhotos(): Boolean {
    val media = post.optJSONArray("media_entities")?.objects().orEmpty()
    val (photos, others) = media.partition { it.mediaInfo?.optString("__typename") == PHOTO }
    val photo = photos.firstOrNull() ?: return false
    post.put("media_entities", JSONArray(others))

    val details = post.getJSONObject("details")
    val links = post.optJSONArray("url_entities")?.objects().orEmpty()
    val shownEnd = details.getJSONArray("display_text_range").getInt(1)
    if (photo.start < shownEnd) {
        post.put("url_entities", JSONArray(links + photo.toLink(photo.start)))
    } else {
        val text = details.getString("full_text")
        val shown = text.substring(0, text.offsetByCodePoints(0, shownEnd))
        val (linked, link) = shown.withLink(photo)
        details.put("full_text", linked)
        details.getJSONArray("display_text_range").put(1, linked.codePoints)
        post.put("url_entities", JSONArray(links.filter { it.start < shownEnd } + link))
    }
    post.optJSONObject("note_tweet")?.optJSONObject("note_tweet_results")?.optJSONObject("result")?.addLink("text", "entity_set", photo)
    post.optJSONObject("grok_translated_post_with_availability")?.optJSONObject("data")?.addLink("translation", "entities", photo)
    return true
}

private fun JSONObject.addLink(textKey: String, entitiesKey: String, photo: JSONObject) {
    val (linked, link) = getString(textKey).withLink(photo)
    val entities = optJSONObject(entitiesKey) ?: return
    put(textKey, linked)
    entities.put("urls", JSONArray(entities.optJSONArray("urls")?.objects().orEmpty() + link))
}

private fun String.withLink(photo: JSONObject): Pair<String, JSONObject> {
    val before = if (isEmpty()) "" else "$this "
    return before + photo.getString("url") to photo.toLink(before.codePoints)
}

private fun JSONObject.toLink(start: Int): JSONObject =
    jsonObject(
        "url" to getString("url"),
        "display_url" to getString("display_url"),
        "expanded_url" to getString("expanded_url"),
        "indices" to listOf(start, start + getString("url").length),
    )

private val JSONObject.start: Int get() = getJSONArray("indices").getInt(0)

private val String.codePoints: Int get() = codePointCount(0, length)
