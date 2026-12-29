// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.api.GraphqlResponse
import app.reseam.x.settings.TimelineSettings

internal object MutedWordFilter : EntryFilter() {
    override val isEnabled: Boolean
        get() = TimelineSettings.hideMutedWords.value

    override fun mayHide(body: String) = MutedWords.get().isNotEmpty()

    override fun hides(post: TimelinePost, response: GraphqlResponse): Boolean {
        val quoted = post.quoted
        return mutes(post, post.texts, response) || quoted != null && mutes(quoted, quoted.textsWithAuthor, response)
    }

    fun mutes(post: TimelinePost, texts: Collection<String>, response: GraphqlResponse): Boolean {
        if (post.author?.let { it in OwnAccounts } == true) return false
        val followed = post.author?.isFollowed == true
        // Searching for a muted word asks to see it.
        val search = response.variables?.optString("query").orEmpty()
        return MutedWords.get().any { word -> !(followed && word.sparesFollowed) && !word.isIn(search) && texts.any(word::isIn) }
    }
}
