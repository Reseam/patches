// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.postfilters.TimelineAccount.Companion.SENSITIVE_PROFILE
import app.reseam.x.settings.TimelineSettings

internal object SensitiveFilter : EntryFilter() {
    private val MARKERS = listOf("\"possibly_sensitive\":true", "\"blurred_image_interstitial\"", "\"$SENSITIVE_PROFILE\"")

    override val isEnabled: Boolean
        get() = TimelineSettings.hideSensitivePosts.value || TimelineSettings.hideSensitiveAccounts.value

    override fun appliesTo(operation: String) = true

    override fun mayHide(body: String) = MARKERS.any { it in body }

    override fun hides(post: TimelinePost): Boolean {
        val author = post.author
        return TimelineSettings.hideSensitivePosts.value && (post.isSensitive || author?.isSensitive == true) ||
            author?.let(::hides) == true
    }

    override fun hides(account: TimelineAccount) =
        TimelineSettings.hideSensitiveAccounts.value && account.isSensitive && !account.isFollowed
}
