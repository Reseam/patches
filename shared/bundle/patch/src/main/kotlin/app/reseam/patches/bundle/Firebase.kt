// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.bundle

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.methods
import app.reseam.patch.points

/**
 * Makes the app's Firebase requests name [packageName] and its original signing certificate, [certificateSha1]. Firebase
 * only serves the package and certificate its API key is restricted to, so a re-signed app gets no push token.
 */
fun PatchRuntime.sendOriginalFirebaseIdentity(packageName: String, certificateSha1: String) {
    mapOf(
        "X-Android-Package" to packageName,
        "X-Android-Cert" to certificateSha1.uppercase(),
    ).forEach { (header, value) ->
        firebaseHeaders(header).all.ifEmpty { error("No Firebase request sets $header") }.forEach {
            it.captureArgumentAs("value", 2, Type.String).before { capture("value").assign(string(value)) }
        }
    }
}

private val firebaseRequests = methods("firebaseRequest") { strings("X-Android-Package", "X-Android-Cert", "x-goog-api-key") }

private fun firebaseHeaders(header: String) = firebaseRequests.points("header:$header") {
    string(header)
    then(within = 4) { invokeVirtual { name("addRequestProperty") } }
}
