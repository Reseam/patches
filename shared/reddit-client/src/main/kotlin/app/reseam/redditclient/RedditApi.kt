// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.redditclient

import android.net.Uri
import org.json.JSONArray

internal class RedditApi(private val fetch: HttpFetch, private val authorization: String) {
    fun comments(link: String, focus: String?, query: Map<String, String>): JSONArray {
        val path = if (focus == null) "comments/$link" else "comments/$link/_/$focus"
        val uri = Uri.parse(API).buildUpon().appendEncodedPath(path).apply {
            query.forEach { (name, value) -> appendQueryParameter(name, value) }
        }.build()
        return JSONArray(fetch.get(uri.toString(), authorization))
    }

    private companion object {
        const val API = "https://oauth.reddit.com"
    }
}
