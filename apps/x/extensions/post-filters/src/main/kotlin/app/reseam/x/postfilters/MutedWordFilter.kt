// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.settings.TimelineSettings

internal object MutedWordFilter : EntryFilter() {
    override val isEnabled: Boolean
        get() = TimelineSettings.hideMutedWords.value

    override fun mayHide(body: String) = MutedWords.get().isNotEmpty()

    override fun hides(post: TimelinePost): Boolean {
        if (post.author?.let { it in OwnAccounts } == true) return false
        val texts = post.texts + post.quoted?.texts.orEmpty()
        val followed = post.author?.isFollowed == true
        return MutedWords.get().any { word -> !(followed && word.sparesFollowed) && texts.any(word::isIn) }
    }
}
