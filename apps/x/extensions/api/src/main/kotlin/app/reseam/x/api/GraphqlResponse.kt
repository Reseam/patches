// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.api

import java.io.IOException
import org.json.JSONObject

/** One GraphQL response from X, parsed on first use and shared by every rewriter. */
class GraphqlResponse(private val request: ApiRequest, val body: String) {
    val operation: String get() = request.operation
    val variables: JSONObject? get() = request.variables
    val json: JSONObject by lazy { JSONObject(body) }
}

/** When a rewriter gets a response: posts are added first, then filtered, and what is left is changed last. */
enum class Stage { Fill, Filter, Change }

/** Changes X's GraphQL responses before the app parses them. */
interface GraphqlRewriter {
    val isEnabled: Boolean

    val stage: Stage get() = Stage.Filter

    /** Edits [GraphqlResponse.json] in place and returns whether it changed anything. */
    fun rewrite(response: GraphqlResponse): Boolean
}

/** Reads X's GraphQL responses as the app gets them, after every rewriter. Runs on OkHttp's thread. */
interface GraphqlObserver {
    val isEnabled: Boolean

    fun observe(response: GraphqlResponse)
}

/** Thrown by a rewriter, makes the request fail: X keeps what it shows and offers to try again. */
class RequestFailure(message: String, cause: Throwable) : IOException(message, cause)
