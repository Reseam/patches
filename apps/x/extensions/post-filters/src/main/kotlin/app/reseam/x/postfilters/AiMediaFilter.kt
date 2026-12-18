// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.settings.TimelineSettings

internal object AiMediaFilter : EntryFilter() {
    override val isEnabled: Boolean
        get() = TimelineSettings.hideAiMediaPosts.value

    override fun mayHide(body: String) = "\"has_ai_generated_media\":true" in body

    override fun hides(post: TimelinePost) = post.hasAiMedia || post.quoted?.hasAiMedia == true
}
