// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PostFilters")

package app.reseam.x.postfilters

import android.content.Context
import app.reseam.runtime.Export
import app.reseam.x.api.register

@Export fun hideSensitive() = register(SensitiveFilter)

@Export fun hideAiMedia() = register(AiMediaFilter)

@Export
fun hideMutedWords(context: Context) {
    initPhotoText(context)
    register(OwnAccounts)
    register(MutedWords)
    register(MutedWordFilter)
    register(NestedQuoteFilter)
    register(PhotoTextFilter)
}

@Export fun hideReplies() = register(ReplyFilter)

@Export fun orderReplyChains() = register(ReplyChains)

@Export
fun hidePaidCheckMarks() {
    register(OwnAccounts)
    register(PaidCheckMarkFilter)
}

@Export fun hideMediaItems() = register(MediaTabFilter)

@Export fun hideBlockedReposts() = register(BlockedAccountFilter)

@Export fun showPhotosAsLinks() = register(PhotoLinks)

@Export fun expectNestedQuote(postId: Long) = NestedQuoteFilter.expect(postId)

@Export fun showRepliedPosts() = register(LoneReplies)
