// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import app.reseam.x.api.GraphqlObserver
import app.reseam.x.api.GraphqlResponse
import java.util.concurrent.ConcurrentHashMap

/** The user's own accounts, whose posts always show. X loads each with a query as it opens. */
internal object OwnAccounts : GraphqlObserver {
    private val ids: MutableSet<String> = ConcurrentHashMap.newKeySet()

    override val isEnabled: Boolean
        get() = PaidCheckMarkFilter.isEnabled || MutedWordFilter.isEnabled

    override fun observe(response: GraphqlResponse) {
        if (response.operation != "ViewerUserQuery") return
        val viewer = response.json.optJSONObject("data")?.optJSONObject("viewer_v2") ?: return
        viewer.optJSONObject("user_results")?.optJSONObject("result")?.let { ids += it.getString("rest_id") }
    }

    operator fun contains(account: TimelineAccount): Boolean = account.id in ids
}
