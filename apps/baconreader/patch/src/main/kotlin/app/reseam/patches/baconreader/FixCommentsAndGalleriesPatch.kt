// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.baconreader

import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.redditclient.fixCommentsAndGalleriesFor
import app.reseam.redditclient.bindings.BlockedEndpoints
import java.net.HttpURLConnection.HTTP_OK

val fixCommentsAndGalleries = fixCommentsAndGalleriesFor(BACONREADER, spoofClient) {
    execute.before {
        val answer = BlockedEndpoints.answer(param(2), param(3), param(4))
        whenNotNull(answer) {
            thisObject.set(response, answer)
            thisObject.set(responseCode, int(HTTP_OK))
            returnValue(int(HTTP_OK))
        }
    }
}

private val restClient = klass("com.onelouder.baconreader.connectivity.RestClient")
private val execute = restClient.method("execute") { paramCount(5) }
private val response = restClient.field("response")
private val responseCode = restClient.field("responseCode")
