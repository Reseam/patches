// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.settings.TimelineSettings

internal object PaidCheckMarkFilter : EntryFilter() {
    override val isEnabled: Boolean
        get() = TimelineSettings.hidePaidCheckMarkPosts.value

    override fun mayHide(body: String) = "\"is_blue_verified\":true" in body

    override fun hides(post: TimelinePost) = post.author?.let { it.hasPaidCheckMark && !it.isFollowed && it !in OwnAccounts } == true
}
