// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 Hushfacebook contributors <https://github.com/SysAdminDoc/Hushfacebook>
// SPDX-License-Identifier: GPL-3.0-only

@file:JvmName("GameAds")

package app.reseam.facebook.ads

import app.reseam.facebook.settings.GameSettings
import app.reseam.runtime.Export
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONException
import org.json.JSONObject

private const val MESSAGE = "No ad is available."
private const val WATCHED = "reseam-watched-"

// The Instant Games SDK's own codes for an ad request it can't serve.
private val rejections = mapOf(
    "getinterstitialadasync" to "CLIENT_UNSUPPORTED_OPERATION",
    "getrewardedvideoasync" to "CLIENT_UNSUPPORTED_OPERATION",
    "loadadasync" to "ADS_NO_FILL",
    "loadbanneradasync" to "ADS_NO_FILL",
    "showadasync" to "ADS_NOT_LOADED",
)

private val instances = AtomicInteger()

@Export
fun intercept(bridge: Any?, message: String?): Boolean {
    if (!GameSettings.blockGameAds.value || message == null) return false
    val json = try {
        JSONObject(message)
    } catch (_: JSONException) {
        return false
    }
    val type = json.optString("type")
    val code = rejections[type] ?: return false
    val content = json.optJSONObject("content") ?: return false
    val promise = content.optString("promiseID").ifEmpty { return false }
    val answer = if (GameSettings.rewardWithoutAd.value) watched(type, content) else null
    if (answer != null) resolve(bridge, promise, answer) else reject(bridge, promise, MESSAGE, code)
    return true
}

private fun watched(type: String, content: JSONObject): JSONObject? = when {
    type == "getrewardedvideoasync" -> JSONObject()
        .put("placementID", content.optString("placementID"))
        .put("adInstanceID", WATCHED + instances.incrementAndGet())
    type in setOf("loadadasync", "showadasync") && content.optString("adInstanceID").startsWith(WATCHED) -> JSONObject()
    else -> null
}

@Export
external fun reject(bridge: Any?, promise: String, message: String, code: String)

@Export
external fun resolve(bridge: Any?, promise: String, data: Any?)
