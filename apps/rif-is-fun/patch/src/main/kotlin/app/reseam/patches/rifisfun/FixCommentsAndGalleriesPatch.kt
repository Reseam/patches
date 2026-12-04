// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.rifisfun

import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patches.redditclient.fixCommentsAndGalleriesFor
import app.reseam.rifisfun.requests.bindings.RifRequests
import java.net.HttpURLConnection.HTTP_OK

val fixCommentsAndGalleries = fixCommentsAndGalleriesFor(RIF_IS_FUN, spoofClient) {
    // The form getters are protected; the request base shares their package, so it can call them.
    val formGetters = formBodies.all.map { body ->
        method("formPairs") {
            calledBy(method("setBody") { calls(body) })
            params()
            returns("[" + pair.descriptor)
        }
    }
    RifRequests.pairName.implement { returnValue(param(0).cast(pair.descriptor).field(pairFirst)) }
    RifRequests.pairValue.implement { returnValue(param(0).cast(pair.descriptor).field(pairSecond)) }

    addAuthorization.captureArgumentAs("request", 0).captureArgumentAs("token", 3).captureArgumentAs("uri", 4).before {
        val request = capture("request")
        withForm(request, formGetters) { form ->
            val answer = RifRequests.answer(capture("uri"), capture("token"), form)
            whenNotNull(answer) {
                request.set(responseCode, int(HTTP_OK))
                returnValue(request.call(parseResponse, answer))
            }
        }
    }
}

private fun CodeScope.withForm(request: ValueRef, getters: List<MethodTarget>, use: CodeScope.(ValueRef) -> Unit) {
    val getter = getters.firstOrNull() ?: return use(nullObject)
    whenInstanceOf(request, getter.owner) { use(request.cast(getter.owner).call(getter)) } otherwise {
        withForm(request, getters.drop(1), use)
    }
}

private val runRequest = method("runRequest") {
    strings("oauth.reddit.com", "https")
    params()
    returns(Type.Object)
}

private val addAuthorization = runRequest.point { invokeVirtual { returns(Type.Void); hasParam("android.net.Uri") } }

private val responseCode = runRequest.field { type(Type.Int) }

private val parseResponse = method("parseResponse") {
    calledBy(runRequest)
    params("java.io.InputStream")
    returns(Type.Object)
}

private val pair = klass("pair") { strings("Pair{") }
private val pairToString = pair.method("toString")
private val pairFirst = pairToString.point { string("Pair{") }.next { field {} }.field("pairFirst")
private val pairSecond = pairToString.point { string(" ") }.next { field {} }.field("pairSecond")

private val formBodies = methods("formBodies") {
    strings("api_type", "json")
    hasParam("[" + pair.descriptor)
}
