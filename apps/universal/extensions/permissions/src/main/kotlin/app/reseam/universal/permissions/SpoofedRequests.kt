// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedRequests")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.app.Activity
import android.app.Fragment
import android.os.Handler
import android.os.Looper
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

/** A request Android only saw part of: the app [asked] for more than was [sent]. */
private class Request(val asked: Array<String>, val sent: Array<String>)

private val requests = ConcurrentHashMap<Int, Request>()

@Export
fun requestPermissions(activity: Activity, permissions: Array<String>, requestCode: Int) =
    request(permissions, requestCode, { activity.requestPermissions(it, requestCode) }) {
        activity.onRequestPermissionsResult(requestCode, permissions, it)
    }

@Export(name = "requestFragmentPermissions")
fun requestPermissions(fragment: Fragment, permissions: Array<String>, requestCode: Int) =
    request(permissions, requestCode, { fragment.requestPermissions(it, requestCode) }) {
        fragment.onRequestPermissionsResult(requestCode, permissions, it)
    }

/** Asks Android only for the permissions that aren't spoofed; [resultGrants] reports the spoofed ones granted. */
private fun request(permissions: Array<String>, requestCode: Int, ask: (Array<String>) -> Unit, answer: (IntArray) -> Unit) {
    val real = permissions.filterNot(::isSpoofed).toTypedArray()

    requests.remove(requestCode)

    if (real.size == permissions.size) return ask(permissions)
    if (real.isEmpty()) {
        Handler(Looper.getMainLooper()).post { answer(IntArray(permissions.size) { GRANTED }) }
        return
    }

    requests[requestCode] = Request(permissions, real)
    ask(real)
}

/** The permissions a result reports: all the app asked for, when Android only saw the ones that aren't spoofed. */
@Export
fun resultPermissions(requestCode: Int, permissions: Array<String>?): Array<String>? =
    requests[requestCode]?.takeIf { it.sent.contentEquals(permissions) }?.asked ?: permissions

/** The grants for [resultPermissions]: granted for each spoofed permission, Android's answer for the others. */
@Export
fun resultGrants(requestCode: Int, permissions: Array<String>?, grantResults: IntArray?): IntArray? {
    if (permissions == null || grantResults == null) return grantResults

    val asked = resultPermissions(requestCode, permissions) ?: return grantResults
    return IntArray(asked.size) { index ->
        val permission = asked[index]
        if (isSpoofed(permission)) return@IntArray GRANTED
        grantResults.getOrNull(permissions.indexOf(permission)) ?: DENIED
    }
}
