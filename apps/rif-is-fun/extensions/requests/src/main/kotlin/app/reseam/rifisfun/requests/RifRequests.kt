// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RifRequests")

package app.reseam.rifisfun.requests

import android.net.Uri
import app.reseam.redditclient.answer
import app.reseam.runtime.Export
import java.io.InputStream

@Export external fun pairName(pair: Any?): Any?

@Export external fun pairValue(pair: Any?): Any?

@Export
fun answer(uri: Uri?, token: String?, formPairs: Array<Any?>?): InputStream? {
    if (uri == null || token.isNullOrEmpty()) return null
    val form = formPairs?.associate { pairName(it).toString() to pairValue(it).toString() }
    return answer(uri.toString(), form, mapOf("Authorization" to "bearer $token"))?.byteInputStream()
}
