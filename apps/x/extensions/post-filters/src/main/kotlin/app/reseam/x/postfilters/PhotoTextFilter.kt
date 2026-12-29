// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.api.GraphqlResponse
import app.reseam.x.api.TIMELINE_WAIT_MS
import app.reseam.x.settings.TimelineSettings

/** Hides posts with a muted word written in a photo, among those [MutedWordFilter] left. */
internal object PhotoTextFilter : EntryFilter() {
    override val isEnabled: Boolean
        get() = MutedWordFilter.isEnabled && TimelineSettings.readPhotoText.value

    override fun mayHide(body: String) = "\"$PHOTO\"" in body && MutedWords.get().isNotEmpty()

    override fun rewrite(response: GraphqlResponse): Boolean {
        if (!appliesTo(response.operation) || !mayHide(response.body)) return false
        // All of them at once, so the timeline waits for the slowest photo and not for each.
        val photos = response.json.timelinePosts().flatMap { it.photosWithQuoted }.toSet()
        textIn(photos, TIMELINE_WAIT_MS)
        return super.rewrite(response)
    }

    override fun hides(post: TimelinePost, response: GraphqlResponse): Boolean =
        listOfNotNull(post, post.quoted).any { MutedWordFilter.mutes(it, textIn(it.photoUrls.toSet(), waitMs = 0).values, response) }

    private val TimelinePost.photosWithQuoted: List<String> get() = photoUrls + quoted?.photoUrls.orEmpty()
}
