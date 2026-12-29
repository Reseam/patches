// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.klass
import app.reseam.patch.patch
import app.reseam.x.api.bindings.PostsById

val postsById = patch {
    compatibleWith(X)
    dependsOn(xApi)

    execute {
        val queryId = storedQueryId(postsQuery)
        PostsById.postsQueryId.implement { returnValue(string(queryId)) }
    }
}

private val postsQuery = klass("postsQuery") { strings("GetPostsByIdsQuery(rest_ids=") }
