// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.api.GraphqlResponse
import app.reseam.x.api.GraphqlRewriter

/** Sorting replies by likes also sorts the posts above the opened one and the replies chained under each reply. */
internal object ReplyChains : GraphqlRewriter {
    override val isEnabled: Boolean get() = true

    override fun rewrite(response: GraphqlResponse): Boolean =
        response.operation == "ConversationTimeline" && response.json.orderReplyChains()
}
