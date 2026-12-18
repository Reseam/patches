// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.api.GraphqlResponse
import app.reseam.x.api.GraphqlRewriter
import app.reseam.x.settings.TimelineSettings

internal object ReplyFilter : GraphqlRewriter {
    override val isEnabled: Boolean
        get() = TimelineSettings.hideReplies.value

    override fun rewrite(response: GraphqlResponse): Boolean =
        response.operation == "ConversationTimeline" &&
            response.json.removeTimelineEntries { it.isReplyThread && !it.isAuthorsThread || it.isNextPage }
}
