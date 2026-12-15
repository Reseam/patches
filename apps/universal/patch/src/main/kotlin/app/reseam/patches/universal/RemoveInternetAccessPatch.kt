// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.patch.BytecodeScope
import app.reseam.patch.patch
import app.reseam.universal.network.bindings.Offline

private const val INTERNET = "android.permission.INTERNET"
private val CONNECTIONS = listOf("java.net.URLConnection", "java.net.HttpURLConnection", "javax.net.ssl.HttpsURLConnection")
private val HTTP_CONNECTIONS = CONNECTIONS.drop(1)

val removeInternetAccess = patch(UniversalPatchStrings.removeInternetAccess) {
    description(UniversalPatchStrings.removeInternetAccessDescription)

    execute {
        // Android lets an app open sockets only while it holds INTERNET, so the system blocks its traffic, native
        // code included, and an update install revokes the permission.
        var removed = 0
        for (name in manifest.components()) {
            manifest.component(name).edit {
                val requests = findByTag("uses-permission") + findByTag("uses-permission-sdk-23")
                for (request in requests) {
                    if (request["android:name"] != INTERNET) continue
                    request.remove()
                    removed++
                }
            }
        }
        if (removed == 0) error("The app does not request internet access")
        log.info("Internet: removed $removed $INTERNET requests from the manifest.")

        log.info("Internet: ${bytecode.redirectLookups()} host lookups and connections fail as an unreachable network.")
    }
}

private fun BytecodeScope.redirectLookups(): Int =
    redirectCalls("java.net.InetAddress", "getAllByName", Offline.getAllByName) +
        redirectCalls("java.net.InetAddress", "getByName", Offline.getByName) +
        CONNECTIONS.sumOf {
            redirectOn(
                it,
                "connect" to Offline.connect,
                "getInputStream" to Offline.getInputStream,
                "getOutputStream" to Offline.getOutputStream,
            )
        } +
        HTTP_CONNECTIONS.sumOf {
            redirectOn(it, "getResponseCode" to Offline.getResponseCode, "getResponseMessage" to Offline.getResponseMessage)
        }
