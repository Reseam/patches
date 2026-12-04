// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.redditclient

import app.reseam.patch.PatchRuntime
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.redditclient.bindings.RedditInterceptor

fun PatchRuntime.answerThroughOkHttp() {
    okHttpClientBuild.before { RedditInterceptor.installRedditAnswers(thisObject) }
    RedditInterceptor.requestBytes.implement {
        val buffer = newInstance(okioBuffer.descriptor)
        param(0).call(requestBodyWriteTo, buffer)
        returnValue(buffer.call(bufferReadBytes))
    }
}

fun PatchRuntime.answerRedgifsThroughOkHttp() {
    okHttpClientBuild.before { RedditInterceptor.installRedgifsAnswers(thisObject) }
}

val okHttpClientBuild = klass($$"okhttp3.OkHttpClient$Builder").method("build")
private val requestBodyWriteTo = klass("okhttp3.RequestBody").method("writeTo")
private val responseBodySource = klass("okhttp3.ResponseBody").method("source")

// okio's Buffer is both the sink a request body writes to and the source a response body reads.
private val okioBuffer = klass("okioBuffer") {
    implements(requestBodyWriteTo.parameterTypes.single())
    implements(responseBodySource.returnType)
}

private val bufferReadBytes = okioBuffer.methods("bufferReadBytes") { params(); returns("[B") }.single()
