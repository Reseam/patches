// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.api.GraphqlResponse
import app.reseam.x.settings.TimelineSettings

internal object BlockedAccountFilter : EntryFilter() {
    override val isEnabled: Boolean
        get() = TimelineSettings.hideBlockedReposts.value

    override fun appliesTo(operation: String) = PROFILE_TIMELINES.any(operation::startsWith)

    override fun mayHide(body: String) = "\"blocking\":true" in body

    override fun hides(post: TimelinePost, response: GraphqlResponse): Boolean {
        val author = post.author ?: return false
        return author.isBlocked && author.id != response.variables?.optString("rest_id")
    }
}
