// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.content.Context
import android.net.http.HttpEngine
import android.os.Build
import android.os.ext.SdkExtensions
import java.net.HttpURLConnection
import java.net.URL

// The update of Android 12 that brought HttpEngine to it.
private const val HTTP_ENGINE_EXTENSION = 7

@Volatile private var httpEngine: Lazy<HttpEngine>? = null

/**
 * Sends the app's requests through Android's HttpEngine where it has one. Java's client tries the addresses of a host
 * in turn and hangs on a network whose IPv6 is set up but dead, where HttpEngine goes on with IPv4.
 */
fun useHttpEngine(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || SdkExtensions.getExtensionVersion(Build.VERSION_CODES.S) < HTTP_ENGINE_EXTENSION) return
    // Its own user agent would name the app's package.
    httpEngine = lazy { HttpEngine.Builder(context).setUserAgent(checkNotNull(System.getProperty("http.agent"))).build() }
}

inline fun <T> openHttp(url: String, block: HttpURLConnection.() -> T): T {
    val connection = openConnection(URL(url))
    return try {
        connection.block()
    } finally {
        connection.disconnect()
    }
}

@PublishedApi
internal fun openConnection(url: URL): HttpURLConnection =
    (httpEngine?.value?.openConnection(url) ?: url.openConnection()) as HttpURLConnection

fun HttpURLConnection.send(body: ByteArray) {
    doOutput = true
    setFixedLengthStreamingMode(body.size)
    outputStream.use { it.write(body) }
}
