// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Offline")

package app.reseam.universal.network

import app.reseam.runtime.Export
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URLConnection
import java.net.UnknownHostException

/*
 * Without the INTERNET permission Android refuses the app's sockets and DNS lookups. A refused socket is an
 * IOException apps expect, but a refused lookup surfaces as a SecurityException, which network libraries rethrow
 * and which crashes the app. These calls turn it into the IOException an unreachable network gives.
 */

private inline fun <T> offline(target: String, call: () -> T): T =
    try {
        call()
    } catch (refused: SecurityException) {
        throw UnknownHostException("$target: no internet access").apply { initCause(refused) }
    }

@Export fun getAllByName(host: String?): Array<InetAddress> = offline(host.toString()) { InetAddress.getAllByName(host) }

@Export fun getByName(host: String?): InetAddress = offline(host.toString()) { InetAddress.getByName(host) }

@Export
@Throws(IOException::class)
fun connect(connection: URLConnection) = offline(connection.url.host) { connection.connect() }

@Export
@Throws(IOException::class)
fun getInputStream(connection: URLConnection): InputStream = offline(connection.url.host) { connection.inputStream }

@Export
@Throws(IOException::class)
fun getOutputStream(connection: URLConnection): OutputStream = offline(connection.url.host) { connection.outputStream }

@Export
@Throws(IOException::class)
fun getResponseCode(connection: HttpURLConnection): Int = offline(connection.url.host) { connection.responseCode }

@Export
@Throws(IOException::class)
fun getResponseMessage(connection: HttpURLConnection): String? = offline(connection.url.host) { connection.responseMessage }
